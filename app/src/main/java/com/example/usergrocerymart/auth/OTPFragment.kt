package com.example.usergrocerymart.auth

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.example.usergrocerymart.R
import com.example.usergrocerymart.activity.UserMainActivity
import com.example.usergrocerymart.databinding.FragmentOTPBinding
import com.example.usergrocerymart.mesg
import com.example.usergrocerymart.viewmodels.authviewmodel
import kotlinx.coroutines.launch

class OTPFragment : Fragment() {
    private val viewModel: authviewmodel by viewModels()
    private var _binding: FragmentOTPBinding? = null
    private val binding get() = _binding!!
    private lateinit var userNumber: String

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentOTPBinding.inflate(inflater, container, false)

        if (!getusrno()) {
            return binding.root
        }
        edituserno()
        observeAuthState()
        sendotp()
        loginbtnclicked()
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.backbtn.setOnClickListener {
            findNavController().navigate(R.id.action_OTPFragment_to_signinFragment)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        mesg.hidedialog()
        _binding = null
    }

    private fun edituserno() {
        val edittext = arrayOf(
            binding.optno1,
            binding.optno2,
            binding.optno3,
            binding.optno4,
            binding.optno5,
            binding.optno6
        )
        for (i in edittext.indices) {
            edittext[i].addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}

                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}

                override fun afterTextChanged(s: Editable?) {
                    if (s?.length == 1) {
                        if (i < edittext.size - 1) {
                            edittext[i + 1].requestFocus()
                        }
                    } else if (s?.length == 0) {
                        if (i > 0) {
                            edittext[i - 1].requestFocus()
                        }
                    }
                }
            })
        }
    }

    private fun getusrno(): Boolean {
        val number = arguments?.getString("number")?.trim().orEmpty()
        if (number.length != 10) {
            mesg.showtoast(requireContext(), "Invalid phone number")
            findNavController().navigate(R.id.action_OTPFragment_to_signinFragment)
            return false
        }
        userNumber = number
        binding.usrphno.text = userNumber
        return true
    }

    private fun observeAuthState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.otpsent.collect { sent ->
                if (sent) {
                    mesg.hidedialog()
                    mesg.showtoast(requireContext(), "OTP Sent...")
                }
            }
        }
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.signindone.collect { done ->
                if (done) {
                    mesg.hidedialog()
                    mesg.showtoast(requireContext(), "Welcome")
                    startActivity(Intent(requireActivity(), UserMainActivity::class.java))
                    requireActivity().finish()
                }
            }
        }
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.errorMessage.collect { error ->
                if (!error.isNullOrBlank()) {
                    mesg.hidedialog()
                    mesg.showtoast(requireContext(), error)
                    viewModel.clearError()
                }
            }
        }
    }

    private fun sendotp() {
        mesg.showdialog(requireContext(), message = "Sending OTP...")
        viewModel.sendotp(userNumber, requireActivity())
    }

    private fun loginbtnclicked() {
        binding.otploginbtn.setOnClickListener {
            val edittext = arrayOf(
                binding.optno1,
                binding.optno2,
                binding.optno3,
                binding.optno4,
                binding.optno5,
                binding.optno6
            )
            val otp = edittext.joinToString("") { it.text?.toString()?.trim().orEmpty() }
            if (otp.length < edittext.size) {
                mesg.showtoast(requireContext(), "Enter 6-digit OTP")
                return@setOnClickListener
            }
            mesg.showdialog(requireContext(), "Verifying OTP...")
            viewModel.signInWithPhoneAuthCredential(otp, userNumber)
        }
    }
}

