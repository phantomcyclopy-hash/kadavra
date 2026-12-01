package com.kadrava.audio.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kadrava.audio.dsp.DitherMode
import com.kadrava.audio.session.ExportContainer
import com.kadrava.audio.session.ExportRate
import com.kadrava.audio.session.ExportTags

/**
 * F8.1, F8.3, F8.4 (0.45.0): how exports are made — WAV or FLAC, bits, sample rate, dither, stereo or mono — and the tags
 * written into them. Saved with the project; the defaults make the same files as before.
 */
@Composable
internal fun ExportOptionsSheet(ui: UiState, vm: KadavraViewModel) {
    val o = ui.exportOptions
    Sheet("Export options", vm.export::closeOptions) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            AeroText(o.summary(ui.exportFormat, ui.session.sampleRate), size = 11.sp, weight = FontWeight.SemiBold, maxLines = 3)
            AeroText("For Export track, mix, all and result. The checked report after each export shows what was written.", size = 10.sp, color = Aero.TextDim, maxLines = 3)

            Label("File")
            Keys {
                EditKey("WAV: plain samples, read everywhere. FLAC: the same samples, lossless and smaller", o.container.label, vm.export::cycleContainer, active = o.container == ExportContainer.FLAC)
                EditKey("Bits per sample: 16, 24 or 32-bit float (FLAC has no float: 32f is written as 24)", o.formatLabel(ui.exportFormat), vm.export::cycleExportFormat)
                EditKey("Stereo, or mono as the average of the two channels", if (o.mono) "Mono" else "Stereo", vm.export::toggleMono, active = o.mono)
            }
            Label("Sample rate")
            Keys {
                EditKey("The session's rate, or a fixed one: converted with the high-quality resampler", o.rate.label, vm.export::cycleRate, active = o.rate != ExportRate.SESSION)
            }
            Label("Dither (16 and 24 bits)")
            Keys {
                EditKey("TPDF: a steady, faint hiss instead of rounding distortion. Shaped: the hiss moved up where the ear hears least. No dither: plain rounding", o.dither.label, vm.export::cycleDither,
                    active = o.dither != DitherMode.TPDF)
            }
            AeroText(when (o.dither) {
                DitherMode.TPDF -> "TPDF: what every export used before. Right for almost everything."
                DitherMode.SHAPED -> "Shaped: about 16 dB less noise below 5 kHz, more above 12 kHz. For 16-bit masters."
                DitherMode.OFF -> "No dither: exact for audio that already is 16- or 24-bit; quiet fades may grain."
            }, size = 10.sp, color = Aero.TextDim, maxLines = 2)

            Label("Tags (empty: none written)")
            TagFields(o.tags, vm.export::setTags)
            Spacer(Modifier.height(4.dp))
            Keys { EditKey("Back to WAV at the session rate, stereo, TPDF, no tags", "Reset", vm.export::resetOptions) }
        }
    }
}

@Composable
private fun Label(text: String) = AeroText(text, size = 11.sp, weight = FontWeight.SemiBold)

@Composable
private fun Keys(content: @Composable () -> Unit) {
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) { content() }
}

@Composable
private fun TagFields(tags: ExportTags, onChange: (ExportTags) -> Unit) {
    // the text is held here while typing (the saved tags are trimmed), and handed over on every change
    var title by remember { mutableStateOf(tags.title) }
    var artist by remember { mutableStateOf(tags.artist) }
    var album by remember { mutableStateOf(tags.album) }
    var date by remember { mutableStateOf(tags.date) }
    var comment by remember { mutableStateOf(tags.comment) }
    fun push() = onChange(ExportTags(title, artist, album, date, comment))
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        TagRow("Title", title) { title = it; push() }
        TagRow("Artist", artist) { artist = it; push() }
        TagRow("Album", album) { album = it; push() }
        TagRow("Date", date) { date = it; push() }
        TagRow("Comment", comment) { comment = it; push() }
    }
}

@Composable
private fun TagRow(label: String, value: String, onChange: (String) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        AeroText(label, size = 10.sp, color = Aero.TextDim, modifier = Modifier.width(64.dp))
        NameField(value, onChange, {}, Modifier.weight(1f))
    }
}
