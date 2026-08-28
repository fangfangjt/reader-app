package com.example.reader.data.parser.epub

import com.example.reader.domain.model.Chapter
import com.example.reader.domain.model.ParsedBook
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipInputStream
import javax.xml.parsers.DocumentBuilderFactory
import org.w3c.dom.Document
import org.w3c.dom.Element
import org.w3c.dom.Node

/**
 * Parses an EPUB (a zip of XHTML + an OPF manifest, per the OCF/OPF specs)
 * into a [ParsedBook], with no third-party EPUB library.
 *
 * Pure JVM code (java.util.zip + javax.xml.parsers only, both identical on
 * Android and the desktop JVM) so the format logic is testable outside of
 * an Android build. [EpubParser] is the thin Android-facing wrapper that
 * reads the content:// URI into bytes and calls [parse].
 */
object EpubDocumentParser {

    fun parse(epubBytes: ByteArray, fallbackTitle: String): ParsedBook {
        val entries = readZipEntries(epubBytes)

        val containerXml = entries["META-INF/container.xml"]
            ?: error("Not a valid EPUB: missing META-INF/container.xml")
        val opfPath = findOpfPath(containerXml)
        val opfBytes = entries[opfPath]
            ?: error("Not a valid EPUB: OPF file '$opfPath' referenced by container.xml is missing")
        val opfDir = opfPath.substringBeforeLast('/', "")

        val opfDoc = parseXml(opfBytes)
        val title = firstElementText(opfDoc, "title") ?: fallbackTitle
        val author = firstElementText(opfDoc, "creator")

        val manifest = parseManifest(opfDoc)
        val spineHrefs = parseSpine(opfDoc, manifest)

        val chapters = spineHrefs.mapNotNull { href ->
            val path = resolvePath(opfDir, href)
            entries[path]?.let { parseChapter(it) }
        }

        return ParsedBook(
            title = title,
            author = author,
            chapters = chapters.ifEmpty { listOf(Chapter(title = null, text = "")) }
        )
    }

    private fun readZipEntries(bytes: ByteArray): Map<String, ByteArray> {
        val entries = mutableMapOf<String, ByteArray>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                if (!entry.isDirectory) {
                    val out = ByteArrayOutputStream()
                    val buffer = ByteArray(8192)
                    var read = zip.read(buffer)
                    while (read >= 0) {
                        out.write(buffer, 0, read)
                        read = zip.read(buffer)
                    }
                    entries[entry.name] = out.toByteArray()
                }
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }
        return entries
    }

    private fun parseXml(bytes: ByteArray): Document {
        val factory = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }
        return factory.newDocumentBuilder().parse(ByteArrayInputStream(bytes))
    }

    private fun findOpfPath(containerXmlBytes: ByteArray): String {
        val doc = parseXml(containerXmlBytes)
        val rootFiles = elements(doc, "rootfile")
        if (rootFiles.length == 0) error("Not a valid EPUB: container.xml has no <rootfile>")
        return (rootFiles.item(0) as Element).getAttribute("full-path")
    }

    /**
     * Matches an element by local name regardless of namespace ("*" wildcard).
     * Real-world EPUBs vary in how carefully they declare xmlns, so matching
     * on namespace alone is too brittle for hand-authored/converted files.
     */
    private fun elements(doc: Document, localName: String) =
        doc.getElementsByTagNameNS("*", localName)

    private fun firstElementText(doc: Document, localName: String): String? {
        val nodes = elements(doc, localName)
        if (nodes.length == 0) return null
        return nodes.item(0).textContent?.trim()?.takeIf { it.isNotEmpty() }
    }

    /** Manifest maps every packaged file's id to its href (relative to the OPF). */
    private fun parseManifest(opfDoc: Document): Map<String, String> {
        val items = elements(opfDoc, "item")
        val manifest = mutableMapOf<String, String>()
        for (i in 0 until items.length) {
            val item = items.item(i) as Element
            val id = item.getAttribute("id")
            val href = item.getAttribute("href")
            if (id.isNotEmpty() && href.isNotEmpty()) manifest[id] = href
        }
        return manifest
    }

    /** Spine lists manifest ids in reading order; resolve to hrefs, skipping anything not in the manifest. */
    private fun parseSpine(opfDoc: Document, manifest: Map<String, String>): List<String> {
        val itemRefs = elements(opfDoc, "itemref")
        val hrefs = mutableListOf<String>()
        for (i in 0 until itemRefs.length) {
            val idref = (itemRefs.item(i) as Element).getAttribute("idref")
            manifest[idref]?.let { hrefs.add(it) }
        }
        return hrefs
    }

    /** Resolves an href from the OPF (which may itself be nested, e.g. "OEBPS/content.opf") against its directory. */
    private fun resolvePath(opfDir: String, href: String): String {
        val decodedHref = java.net.URLDecoder.decode(href.substringBefore('#'), "UTF-8")
        val combined = if (opfDir.isEmpty()) decodedHref else "$opfDir/$decodedHref"
        val resolved = mutableListOf<String>()
        for (part in combined.split("/")) {
            when (part) {
                "", "." -> Unit
                ".." -> if (resolved.isNotEmpty()) resolved.removeAt(resolved.size - 1)
                else -> resolved.add(part)
            }
        }
        return resolved.joinToString("/")
    }

    private val BLOCK_TAGS = setOf("p", "div", "h1", "h2", "h3", "h4", "h5", "h6", "li")
    private val HEADING_TAGS = setOf("h1", "h2", "h3")

    /** Extracts a chapter title (first heading) and plain text from an XHTML content document. */
    private fun parseChapter(bytes: ByteArray): Chapter {
        return try {
            val doc = parseXml(bytes)
            val body = elements(doc, "body").item(0) ?: doc.documentElement
            Chapter(title = firstHeadingText(body), text = extractText(body).trim())
        } catch (e: Exception) {
            // Some "EPUB" files ship near-HTML rather than strict XHTML (unescaped
            // &, unclosed <br>, ...); fall back to a tolerant tag strip rather than
            // dropping the whole chapter because one file doesn't parse as XML.
            Chapter(title = null, text = stripTagsFallback(bytes.toString(Charsets.UTF_8)))
        }
    }

    private fun firstHeadingText(node: Node): String? {
        if (node.nodeType == Node.ELEMENT_NODE && node.localName?.lowercase() in HEADING_TAGS) {
            return node.textContent?.trim()?.takeIf { it.isNotEmpty() }
        }
        val children = node.childNodes
        for (i in 0 until children.length) {
            firstHeadingText(children.item(i))?.let { return it }
        }
        return null
    }

    private fun extractText(node: Node): String {
        val sb = StringBuilder()
        fun walk(n: Node) {
            when (n.nodeType) {
                // Pretty-printed XHTML has newlines/indentation between tags as text
                // nodes; collapse that to single spaces so it doesn't leak into the
                // reading text. Real paragraph/line breaks come from BLOCK_TAGS/<br>
                // below, not from source formatting.
                Node.TEXT_NODE -> sb.append(n.nodeValue?.replace(Regex("\\s+"), " "))
                Node.ELEMENT_NODE -> {
                    val name = n.localName?.lowercase()
                    val children = n.childNodes
                    for (i in 0 until children.length) walk(children.item(i))
                    if (name in BLOCK_TAGS) sb.append("\n\n") else if (name == "br") sb.append("\n")
                }
            }
        }
        walk(node)
        return normalizeWhitespace(sb.toString())
    }

    private fun normalizeWhitespace(text: String): String = text
        .replace(Regex("[ \t]*\n[ \t]*"), "\n") // drop spaces hugging a line break
        .replace(Regex("\n{3,}"), "\n\n")
        .replace(Regex(" {2,}"), " ")
        .trim()

    private fun stripTagsFallback(html: String): String = normalizeWhitespace(
        html
            .replace(Regex("<(script|style)[^>]*>.*?</\\1>", RegexOption.DOT_MATCHES_ALL), "")
            .replace(Regex("<br\\s*/?>", RegexOption.IGNORE_CASE), "\n")
            .replace(Regex("</p>", RegexOption.IGNORE_CASE), "\n\n")
            .replace(Regex("<[^>]+>"), "")
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
    )
}
