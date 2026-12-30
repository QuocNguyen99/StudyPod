package app.studypod.ios

import app.studypod.core.FilePicker
import app.studypod.core.PickKind
import app.studypod.core.PickedFile
import app.studypod.core.newId
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import okio.Path
import okio.Path.Companion.toPath
import platform.Foundation.NSData
import platform.Foundation.NSFileManager
import platform.Foundation.NSURL
import platform.Foundation.writeToURL
import platform.PhotosUI.PHPickerConfiguration
import platform.PhotosUI.PHPickerFilter
import platform.PhotosUI.PHPickerResult
import platform.PhotosUI.PHPickerViewController
import platform.PhotosUI.PHPickerViewControllerDelegateProtocol
import platform.UIKit.UIAdaptivePresentationControllerDelegateProtocol
import platform.UIKit.UIApplication
import platform.UIKit.UIDocumentPickerDelegateProtocol
import platform.UIKit.UIDocumentPickerViewController
import platform.UIKit.UIImage
import platform.UIKit.UIImageJPEGRepresentation
import platform.UIKit.UIPresentationController
import platform.UIKit.UIViewController
import platform.UIKit.UIWindow
import platform.UIKit.UIWindowScene
import platform.UIKit.presentationController
import platform.UniformTypeIdentifiers.UTTypeAudio
import platform.UniformTypeIdentifiers.UTTypeImage
import platform.UniformTypeIdentifiers.UTTypeZIP
import platform.darwin.NSObject

/** Songs come from the Files app, pictures from the photo library. Neither needs a permission. */
@OptIn(ExperimentalForeignApi::class)
class IosFilePicker(private val inbox: Path) : FilePicker {
    /** UIKit keeps only weak references to delegates. */
    private var delegate: NSObject? = null

    override suspend fun pick(kind: PickKind, multiple: Boolean): List<PickedFile> {
        val top = topController() ?: return emptyList()
        return when (kind) {
            PickKind.Audio -> pickSongs(top, multiple)
            PickKind.Image -> pickPictures(top, multiple)
        }.also { delegate = null }
    }

    private suspend fun pickSongs(top: UIViewController, multiple: Boolean): List<PickedFile> {
        val chosen = CompletableDeferred<List<NSURL>>()
        // asCopy gives files the app owns, so no access to the original folder has to be kept open.
        val picker = UIDocumentPickerViewController(forOpeningContentTypes = listOf(UTTypeAudio, UTTypeZIP), asCopy = true)
        picker.allowsMultipleSelection = multiple
        val delegate = object : NSObject(), UIDocumentPickerDelegateProtocol {
            override fun documentPicker(controller: UIDocumentPickerViewController, didPickDocumentsAtURLs: List<*>) {
                chosen.complete(didPickDocumentsAtURLs.filterIsInstance<NSURL>())
            }

            override fun documentPickerWasCancelled(controller: UIDocumentPickerViewController) {
                chosen.complete(emptyList())
            }
        }
        this.delegate = delegate
        picker.delegate = delegate
        top.presentViewController(picker, animated = true, completion = null)
        return chosen.await().mapNotNull { url -> url.path?.let { PickedFile(it.toPath(), url.lastPathComponent ?: it) } }
    }

    private suspend fun pickPictures(top: UIViewController, multiple: Boolean): List<PickedFile> {
        val chosen = CompletableDeferred<List<PHPickerResult>>()
        val setup = PHPickerConfiguration()
        setup.filter = PHPickerFilter.imagesFilter
        setup.selectionLimit = if (multiple) 0 else 1
        val picker = PHPickerViewController(configuration = setup)
        val delegate = object : NSObject(), PHPickerViewControllerDelegateProtocol, UIAdaptivePresentationControllerDelegateProtocol {
            override fun picker(picker: PHPickerViewController, didFinishPicking: List<*>) {
                picker.dismissViewControllerAnimated(true, completion = null)
                chosen.complete(didFinishPicking.filterIsInstance<PHPickerResult>())
            }

            // Swiping the sheet down does not call the picker's own delegate.
            override fun presentationControllerDidDismiss(presentationController: UIPresentationController) {
                chosen.complete(emptyList())
            }
        }
        this.delegate = delegate
        picker.delegate = delegate
        top.presentViewController(picker, animated = true, completion = null)
        picker.presentationController?.delegate = delegate
        return chosen.await().mapNotNull { load(it) }
    }

    private suspend fun load(result: PHPickerResult): PickedFile? {
        val loaded = CompletableDeferred<NSData?>()
        result.itemProvider.loadDataRepresentationForTypeIdentifier(UTTypeImage.identifier) { data, _ -> loaded.complete(data) }
        val data = loaded.await() ?: return null
        return withContext(Dispatchers.IO) {
            // Photos may be HEIC, which the drawing code cannot read, and far larger than a sticker needs.
            val picture = UIImage.imageWithData(data)?.let { shrink(it, 1024.0) } ?: return@withContext null
            val jpeg = UIImageJPEGRepresentation(picture, 0.88) ?: return@withContext null
            NSFileManager.defaultManager.createDirectoryAtPath(inbox.toString(), true, null, null)
            val file = inbox / "${newId()}.jpg"
            if (jpeg.writeToURL(file.toUrl(), atomically = true)) PickedFile(file, file.name) else null
        }
    }
}

internal fun topController(): UIViewController? {
    val windows = UIApplication.sharedApplication.connectedScenes.filterIsInstance<UIWindowScene>()
        .flatMap { it.windows.filterIsInstance<UIWindow>() }
    var top = (windows.firstOrNull { it.isKeyWindow() } ?: windows.firstOrNull())?.rootViewController
    while (true) top = top?.presentedViewController ?: return top
}
