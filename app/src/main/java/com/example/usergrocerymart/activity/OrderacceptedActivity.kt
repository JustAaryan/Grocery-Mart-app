package com.example.usergrocerymart.activity

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.View
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.navigation.findNavController
import com.example.usergrocerymart.R
import com.example.usergrocerymart.databinding.ActivityOrderacceptedBinding

class OrderacceptedActivity : AppCompatActivity() {
    private lateinit var binding: ActivityOrderacceptedBinding
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
       binding = ActivityOrderacceptedBinding.inflate(layoutInflater)
        setContentView(binding.root)
      gotohome()
        setstatusbarcolor()
        }

    private fun gotohome() {

        binding.btnGoHome.setOnClickListener{
            val intent = Intent(this, UserMainActivity::class.java)
            // Flags to clear the backstack
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
        }
    }
    private fun setstatusbarcolor(){
        window?.apply{
            val statusbarcolor= ContextCompat.getColor(this@OrderacceptedActivity, R.color.teal)
            statusBarColor=statusbarcolor
            if(Build.VERSION.SDK_INT>= Build.VERSION_CODES.M){
                decorView.systemUiVisibility= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
            }
        }
    }


}