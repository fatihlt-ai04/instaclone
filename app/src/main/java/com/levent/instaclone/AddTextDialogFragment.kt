package com.levent.instaclone

import android.app.Dialog
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.widget.EditText
import android.widget.TextView
import androidx.fragment.app.DialogFragment
import com.levent.instaclone.R

class AddTextDialogFragment : DialogFragment() {

    private var onTextAdded: ((String) -> Unit)? = null

    // Bu fonksiyonu Activity'den çağıracağız
    fun setOnTextAddedListener(listener: (String) -> Unit) {
        onTextAdded = listener
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val dialog = super.onCreateDialog(savedInstanceState)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT)) // Arka plan şeffaf
        return dialog
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.dialog_add_text, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val etStoryText = view.findViewById<EditText>(R.id.etStoryText)
        val btnDone = view.findViewById<TextView>(R.id.btnDone)

        // Otomatik klavye açmak için (isteğe bağlı)
        etStoryText.requestFocus()

        btnDone.setOnClickListener {
            val text = etStoryText.text.toString()
            if (text.isNotEmpty()) {
                onTextAdded?.invoke(text)
            }
            dismiss() // Pencereyi kapat
        }
    }

    override fun onStart() {
        super.onStart()
        // Tam ekran yap
        dialog?.window?.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
    }
}