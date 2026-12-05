package com.example.usergrocerymart.auth

import android.os.Build
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import androidx.core.content.ContextCompat
import androidx.navigation.fragment.findNavController
import com.example.usergrocerymart.R
import com.example.usergrocerymart.databinding.FragmentSigninBinding
import com.example.usergrocerymart.mesg


class SigninFragment : Fragment() {
    private var _binding: FragmentSigninBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSigninBinding.inflate(inflater, container, false)
        setstatusbarcolor()

        getusernumber()
        oncontinuebuttnclick()
        return binding.root
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun oncontinuebuttnclick() {
        binding.btncontinue.setOnClickListener {
            val number = binding.userno.text?.toString()?.trim().orEmpty()
            if (number.length != 10 || !number.all { it.isDigit() }) {
                mesg.showtoast(requireContext(), "Enter Valid 10-Digit Phone No")
            } else {
                val bundle = Bundle()
                bundle.putString("number", number)
                findNavController().navigate(R.id.action_signinFragment_to_OTPFragment, bundle)
            }
        }
    }

    private fun getusernumber() {
        binding.userno.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(p0: CharSequence?, p1: Int, p2: Int, p3: Int) {}

            override fun onTextChanged(number: CharSequence?, p1: Int, p2: Int, p3: Int) {
                val len = number?.trim()?.length ?: 0
                if (len == 10) {
                    binding.btncontinue.setBackgroundColor(ContextCompat.getColor(requireContext(), R.color.darkgreen))
                } else {
                    binding.btncontinue.setBackgroundColor(ContextCompat.getColor(requireContext(), R.color.lightgray))
                }
            }

            override fun afterTextChanged(p0: Editable?) {}
        })
    }

    private fun setstatusbarcolor() {
        activity?.window?.apply {
            val statusbarcolor = ContextCompat.getColor(requireContext(), R.color.darkgreen)
            statusBarColor = statusbarcolor
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
            }
        }
    }
}