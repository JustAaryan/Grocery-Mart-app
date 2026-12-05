package com.example.usergrocerymart

import android.app.Activity
import android.view.LayoutInflater
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import com.example.usergrocerymart.databinding.ProgressDialogBinding
import com.google.firebase.auth.FirebaseAuth

object mesg {
    private var dialog: AlertDialog? = null

    fun showdialog(context: android.content.Context, message: String) {
        hidedialog()
        if (context is Activity && (context.isFinishing || context.isDestroyed)) return
        val progress = ProgressDialogBinding.inflate(LayoutInflater.from(context))
        progress.Message.text = message
        dialog = AlertDialog.Builder(context)
            .setView(progress.root)
            .setCancelable(false)
            .create()
        dialog?.show()
    }

    fun hidedialog() {
        try {
            if (dialog?.isShowing == true) {
                dialog?.dismiss()
            }
        } catch (_: Exception) {
        } finally {
            dialog = null
        }
    }

    fun showtoast(context: android.content.Context, message: String) {
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }
    private var firebaseAuthInstance:FirebaseAuth?=null
    fun getAuthInstance(): FirebaseAuth{
        if(firebaseAuthInstance==null){
            firebaseAuthInstance=FirebaseAuth.getInstance()
        }
        return firebaseAuthInstance!!
    }

fun getcurrentuserid() : String{
    return FirebaseAuth.getInstance().currentUser?.uid ?:""
}
    fun returnRandomID(): String = (1..10).map { (('A'..'Z') + ('a'..'z') + ('0'..'9')).random() }.joinToString("")
}