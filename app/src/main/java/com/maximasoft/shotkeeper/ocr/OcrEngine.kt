package com.maximasoft.shotkeeper.ocr

import android.content.Context
import android.content.res.Resources
import android.net.Uri
import com.google.mlkit.common.MlKitException
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.TextRecognizer
import com.google.mlkit.vision.text.TextRecognizerOptionsInterface
import com.google.mlkit.vision.text.chinese.ChineseTextRecognizerOptions
import com.google.mlkit.vision.text.devanagari.DevanagariTextRecognizerOptions
import com.google.mlkit.vision.text.japanese.JapaneseTextRecognizerOptions
import com.google.mlkit.vision.text.korean.KoreanTextRecognizerOptions
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

sealed interface OcrResult {
    data class Text(val text: String) : OcrResult
    data object Unreadable : OcrResult
    /** The script model is still being downloaded by Google Play services: try later. */
    data object NotReady : OcrResult
}

/** On-device text recognition (Google ML Kit). Never touches the network itself. */
class OcrEngine(private val context: Context) {

    private val recognizer: TextRecognizer by lazy { TextRecognition.getClient(optionsForPhone()) }

    /** Script model by the phone's language; every model also reads Latin letters. */
    private fun optionsForPhone(): TextRecognizerOptionsInterface =
        when (Resources.getSystem().configuration.locales[0].language) {
            "zh" -> ChineseTextRecognizerOptions.Builder().build()
            "ja" -> JapaneseTextRecognizerOptions.Builder().build()
            "ko" -> KoreanTextRecognizerOptions.Builder().build()
            "hi", "mr", "ne" -> DevanagariTextRecognizerOptions.Builder().build()
            else -> TextRecognizerOptions.DEFAULT_OPTIONS // bundled Latin: TR, EN, DE, FR, ES, IT, PT, ID…
        }

    suspend fun read(uri: Uri): OcrResult = try {
        val image = InputImage.fromFilePath(context, uri)
        OcrResult.Text(recognizer.process(image).await().text)
    } catch (e: CancellationException) {
        throw e
    } catch (e: MlKitException) {
        if (e.errorCode == MlKitException.UNAVAILABLE) OcrResult.NotReady else OcrResult.Unreadable
    } catch (e: Exception) {
        OcrResult.Unreadable // deleted meanwhile, corrupt file, out of memory…
    }
}
