package org.hwyl.sexytopo.demo

import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ByteVar
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.get
import kotlinx.cinterop.reinterpret
import kotlinx.cinterop.usePinned
import org.hwyl.sexytopo.shared.io.store.FileStore
import platform.Foundation.NSData
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSString
import platform.Foundation.NSURL
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.NSUserDomainMask
import platform.Foundation.create
import platform.Foundation.stringWithContentsOfURL
import platform.Foundation.writeToFile
import platform.Foundation.writeToURL
import platform.posix.fclose
import platform.posix.fopen
import platform.posix.fwrite

/**
 * A [FileStore] over the app's Documents directory.
 *
 * Documents rather than a private container, deliberately: with `UIFileSharingEnabled` and
 * `LSSupportsOpeningDocumentsInPlace` in `Info.plist` — both already set — everything written here
 * shows up in the Files app under "On My iPhone / SexyTopo". That is the iOS counterpart of the
 * Storage Access Framework folder the Android app uses, and it means a surveyor can hand the
 * `.data.json` to Therion or email it without the app needing a share sheet of its own.
 *
 * Paths are lists of names throughout, so nothing here has to agree with any other platform about
 * separators.
 */
@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
class DocumentsFileStore : FileStore {

    private val fileManager = NSFileManager.defaultManager

    private val root: String =
        (
            NSSearchPathForDirectoriesInDomains(
                NSDocumentDirectory,
                NSUserDomainMask,
                true,
            ).firstOrNull() as? String
        ) ?: NSTemporaryFallback

    private fun pathOf(path: List<String>): String =
        if (path.isEmpty()) root else root + "/" + path.joinToString("/")

    private fun urlOf(path: List<String>): NSURL = NSURL.fileURLWithPath(pathOf(path))

    override fun exists(path: List<String>): Boolean =
        fileManager.fileExistsAtPath(pathOf(path))

    override fun isDirectory(path: List<String>): Boolean {
        // The two-argument form needs a pointer out-param; asking the contents instead avoids the
        // cinterop dance and answers the same question for our purposes.
        if (!exists(path)) return false
        return fileManager.contentsOfDirectoryAtPath(pathOf(path), null) != null
    }

    override fun list(path: List<String>): List<String> =
        (fileManager.contentsOfDirectoryAtPath(pathOf(path), null) ?: emptyList<Any?>())
            .filterIsInstance<String>()
            .sorted()

    override fun readText(path: List<String>): String? =
        NSString.stringWithContentsOfURL(urlOf(path), NSUTF8StringEncoding, null) as String?

    override fun writeText(path: List<String>, content: String) {
        createDirectory(path.dropLast(1))
        (content as NSString).writeToURL(urlOf(path), true, NSUTF8StringEncoding, null)
    }

    /**
     * The bytes of a file, for the one caller that needs them: PocketTopo's binary `.top`.
     *
     * `NSData` copied into a Kotlin `ByteArray` rather than wrapped, because the array outlives
     * this function and the `NSData`'s buffer is only guaranteed while it is alive.
     */
    override fun readBytes(path: List<String>): ByteArray? {
        val data = fileManager.contentsAtPath(pathOf(path)) ?: return null
        val length = data.length.toInt()
        if (length == 0) return ByteArray(0)
        val start = data.bytes?.reinterpret<ByteVar>() ?: return null
        return ByteArray(length) { index -> start[index] }
    }

    /**
     * The bytes of a photograph, written where the Files app can see them like everything else.
     *
     * The `NSData` construction is copied deliberately from `saveBinaryFile` and
     * `CoreBluetoothTransport.toNSData`, which is the one piece of this kind a macOS runner has
     * actually compiled: pin the array, take its address, and hand the pointer and a length over.
     * The empty case is separate because `addressOf(0)` on an empty array has no element to
     * address.
     *
     * The `writeToFile` result is discarded, as `writeText` above discards `writeToURL`'s: this
     * interface returns nothing, and the caller finds out the same way it would there.
     */
    override fun writeBytes(path: List<String>, bytes: ByteArray) {
        createDirectory(path.dropLast(1))
        val data =
            if (bytes.isEmpty()) {
                NSData()
            } else {
                bytes.usePinned { pinned ->
                    NSData.create(bytes = pinned.addressOf(0), length = bytes.size.toULong())
                }
            }
        data.writeToFile(pathOf(path), true)
    }

    /** A real append, in C's own append mode: a raw scan recording grows by megabytes. */
    override fun appendBytes(path: List<String>, bytes: ByteArray) {
        if (bytes.isEmpty()) return
        createDirectory(path.dropLast(1))
        val file = fopen(pathOf(path), "ab") ?: return
        try {
            bytes.usePinned { pinned -> fwrite(pinned.addressOf(0), 1u, bytes.size.toULong(), file) }
        } finally {
            fclose(file)
        }
    }

    override fun createDirectory(path: List<String>) {
        if (path.isEmpty()) return
        fileManager.createDirectoryAtPath(pathOf(path), true, null, null)
    }

    override fun delete(path: List<String>): Boolean {
        if (!exists(path)) return false
        return fileManager.removeItemAtPath(pathOf(path), null)
    }

    override fun move(from: List<String>, to: List<String>): Boolean {
        if (!exists(from)) return false
        createDirectory(to.dropLast(1))
        if (exists(to)) delete(to)
        return fileManager.moveItemAtPath(pathOf(from), pathOf(to), null)
    }

    private companion object {
        /** Only reachable if the OS reports no Documents directory, which should not happen. */
        const val NSTemporaryFallback = "/tmp"
    }
}

actual fun platformFileStore(): FileStore = DocumentsFileStore()
