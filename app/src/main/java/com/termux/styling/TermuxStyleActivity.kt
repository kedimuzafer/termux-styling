package com.termux.styling

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.text.SpannableString
import android.text.method.LinkMovementMethod
import android.text.util.Linkify
import android.util.AtomicFile
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.view.WindowManager
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import java.io.File
import java.util.Properties
import java.io.IOException
import java.nio.charset.StandardCharsets
import java.util.*

const val DEFAULT_FILENAME = "Default"
const val SAMPLE_LINE = "~ $ ls -la  #  echo \"merhaba\""

fun capitalize(str: String): String {
    var lastWhitespace = true
    val chars = str.toCharArray()
    for (i in chars.indices) {
        if (Character.isLetter(chars[i])) {
            if (lastWhitespace) chars[i] = Character.toUpperCase(chars[i])
            lastWhitespace = false
        } else {
            lastWhitespace = Character.isWhitespace(chars[i])
        }
    }
    return String(chars)
}

class TermuxStyleActivity : Activity() {

    internal class Selectable(val fileName: String) {
        val displayName: String
        /** Renk semalari icin okunan degerler; font veya varsayilan secim icin null. */
        var background: Int? = null
        var foreground: Int? = null
        var ansi: List<Int> = emptyList()
        /** Fontlar icin yuklenen yazi tipi. */
        var typeface: Typeface? = null

        init {
            var name = fileName.replace('-', ' ')
            val dotIndex = name.lastIndexOf('.')
            if (dotIndex != -1) name = name.substring(0, dotIndex)

            this.displayName = capitalize(name)
        }

        override fun toString(): String {
            return displayName
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Avoid dim behind:
        window.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
        setContentView(R.layout.layout)

        val colorSpinner = findViewById<Button>(R.id.color_spinner)
        val fontSpinner = findViewById<Button>(R.id.font_spinner)

        val colorAdapter = PreviewAdapter(true)

        colorSpinner.setOnClickListener {
            val dialog = AlertDialog.Builder(this@TermuxStyleActivity).setAdapter(colorAdapter) { _, which -> copyFile(colorAdapter.getItem(which), true) }.create()
            dialog.setOnShowListener {
                val lv = dialog.listView
                lv.setOnItemLongClickListener { _, _, position, _ ->
                    showLicense(colorAdapter.getItem(position) as Selectable, true)
                    true
                }
            }
            dialog.show()
        }

        val fontAdapter = PreviewAdapter(false)
        fontSpinner.setOnClickListener {
            val dialog = AlertDialog.Builder(this@TermuxStyleActivity).setAdapter(fontAdapter) { _, which -> copyFile(fontAdapter.getItem(which), false) }.create()
            dialog.setOnShowListener {
                val lv = dialog.listView
                lv.setOnItemLongClickListener { _, _, position, _ ->
                    showLicense(fontAdapter.getItem(position) as Selectable, false)
                    true
                }
            }
            dialog.show()
        }

        val colorList = ArrayList<Selectable>()
        val fontList = ArrayList<Selectable>()
        for (assetType in arrayOf("colors", "fonts")) {
            val isColors = assetType == "colors"
            val assetsFileExtension = if (isColors) ".properties" else ".ttf"
            val currentList = if (isColors) colorList else fontList

            currentList.add(Selectable(if (isColors) DEFAULT_FILENAME else DEFAULT_FILENAME))

            try {
                assets.list(assetType)!!
                        .filter { it.endsWith(assetsFileExtension) }
                        .forEach {
                            val selectable = Selectable(it)
                            if (isColors) loadColorPreview(selectable) else loadFontPreview(selectable)
                            currentList.add(selectable)
                        }
            } catch (e: IOException) {
                throw RuntimeException(e)
            }

        }

        colorAdapter.addAll(colorList)
        fontAdapter.addAll(fontList)
    }


    /**
     * Listeyi duz metin yerine onizlemeli gosterir: renk semalarinda satirin arka plani ve yazi
     * rengi o semadan gelir, altta ANSI renkleri serit halinde durur; fontlarda ornek metin o yazi
     * tipiyle cizilir. Boylece secmeden once nasil gorunecegi anlasilir.
     */
    private inner class PreviewAdapter(val isColors: Boolean) :
        ArrayAdapter<Selectable>(this, R.layout.preview_row) {

        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val row = convertView
                ?: LayoutInflater.from(context).inflate(R.layout.preview_row, parent, false)
            val item = getItem(position)!!

            val root = row.findViewById<LinearLayout>(R.id.preview_root)
            val name = row.findViewById<TextView>(R.id.preview_name)
            val sample = row.findViewById<TextView>(R.id.preview_sample)
            val swatches = row.findViewById<LinearLayout>(R.id.preview_swatches)

            name.text = item.displayName
            sample.text = SAMPLE_LINE
            swatches.removeAllViews()

            if (isColors) {
                val bg = item.background ?: Color.BLACK
                val fg = item.foreground ?: Color.WHITE
                root.setBackgroundColor(bg)
                name.setTextColor(fg)
                sample.setTextColor(fg)
                sample.typeface = Typeface.MONOSPACE
                swatches.visibility = View.VISIBLE
                for (color in item.ansi) {
                    val swatch = View(context)
                    val params = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f)
                    swatch.layoutParams = params
                    swatch.setBackgroundColor(color)
                    swatches.addView(swatch)
                }
            } else {
                root.setBackgroundColor(Color.BLACK)
                name.setTextColor(Color.WHITE)
                sample.setTextColor(Color.WHITE)
                sample.typeface = item.typeface ?: Typeface.MONOSPACE
                swatches.visibility = View.GONE
            }
            return row
        }

        override fun getDropDownView(position: Int, convertView: View?, parent: ViewGroup): View =
            getView(position, convertView, parent)
    }

    /** Bir renk semasi dosyasini okuyup onizleme icin gereken renkleri {@code item} icine yazar. */
    private fun loadColorPreview(item: Selectable) {
        if (item.fileName == DEFAULT_FILENAME) return
        try {
            val props = Properties()
            assets.open("colors/" + item.fileName).use { props.load(it) }
            item.background = parseColor(props.getProperty("background"))
            item.foreground = parseColor(props.getProperty("foreground"))
            item.ansi = (1..6).mapNotNull { parseColor(props.getProperty("color$it")) }
        } catch (e: Exception) {
            // Okunamayan sema onizlemesiz kalir, listeden dusmez.
        }
    }

    /** Bir font dosyasini onizlemede kullanmak uzere yukler. */
    private fun loadFontPreview(item: Selectable) {
        if (item.fileName == DEFAULT_FILENAME) return
        try {
            item.typeface = Typeface.createFromAsset(assets, "fonts/" + item.fileName)
        } catch (e: Exception) {
            // Yuklenemeyen font varsayilan monospace ile gosterilir.
        }
    }

    private fun parseColor(value: String?): Int? =
        try { if (value == null) null else Color.parseColor(value.trim()) } catch (e: Exception) { null }

    private fun showLicense(mCurrentSelectable: Selectable, colors: Boolean) {
        try {
            val assetsFolder = if (colors) "colors" else "fonts"
            var fileName = mCurrentSelectable.fileName
            val dotIndex = fileName.lastIndexOf('.')
            if (dotIndex != -1) fileName = fileName.substring(0, dotIndex)
            fileName += ".txt"

            assets.open("$assetsFolder/$fileName").use { `in` ->
                val buffer = ByteArray(`in`.available())
                `in`.read(buffer)
                val license = SpannableString(String(buffer))
                Linkify.addLinks(license, Linkify.ALL)
                val dialog = AlertDialog.Builder(this)
                        .setTitle(mCurrentSelectable.displayName)
                        .setMessage(license)
                        .setPositiveButton(android.R.string.ok, null)
                        .show()
                (dialog.findViewById<View>(android.R.id.message) as TextView).movementMethod = LinkMovementMethod.getInstance()
            }
        } catch (e: IOException) {
            // Ignore.
        }

    }

    private fun copyFile(mCurrentSelectable: Selectable?, colors: Boolean) {
        val outputFile = if (colors) "colors.properties" else "font.ttf"
        try {
            val assetsFolder = if (colors) "colors" else "fonts"

            val context = createPackageContext("com.termux", Context.CONTEXT_IGNORE_SECURITY)
            val homeDir = File(context.filesDir, "home")
            val termuxDir = File(homeDir, ".termux")
            if (!(termuxDir.isDirectory || termuxDir.mkdirs()))
                throw RuntimeException("Cannot create termux dir=" + termuxDir.absolutePath)

            // Use canonicalFile to follow a possible symlink:
            val destinationFile = File(termuxDir, outputFile).canonicalFile
            // Fix for if the user has messed up with chmod:
            destinationFile.setWritable(true)
            destinationFile.parentFile?.setWritable(true)
            destinationFile.parentFile?.setExecutable(true)

            val defaultChoice = mCurrentSelectable!!.fileName == DEFAULT_FILENAME
            val atomicFile = AtomicFile(destinationFile)
            val out = atomicFile.startWrite()
            if (defaultChoice) {
                if (colors) {
                    val comment = "# Using default color theme.".toByteArray(StandardCharsets.UTF_8)
                    out.write(comment)
                } else {
                    // Just leave an empty font file as a marker.
                }
            } else {
                assets.open(assetsFolder + "/" + mCurrentSelectable.fileName).use {
                    it.copyTo(out)
                }
            }
            atomicFile.finishWrite(out)

            // Note: Must match constant in Term#onCreate():
            val actionReload = "com.termux.app.reload_style"
            val executeIntent = Intent(actionReload)
            executeIntent.putExtra(actionReload, if (colors) "colors" else "font")
            sendBroadcast(executeIntent)
        } catch (e: Exception) {
            Log.w("termux", "Failed to write $outputFile", e)
            val message = resources.getString(R.string.writing_failed) + e.message
            Toast.makeText(this, message, Toast.LENGTH_LONG).show()
        }

    }

}
