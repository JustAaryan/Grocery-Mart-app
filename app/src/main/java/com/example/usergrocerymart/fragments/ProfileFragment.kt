package com.example.usergrocerymart.fragments

import android.content.Intent
import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.example.usergrocerymart.R
import com.example.usergrocerymart.activity.AuthMainActivity
import com.example.usergrocerymart.databinding.AddressBookBinding
import com.example.usergrocerymart.databinding.FragmentProfileBinding
import com.example.usergrocerymart.mesg
import com.example.usergrocerymart.viewmodels.UserViewModel
import kotlinx.coroutines.launch

class ProfileFragment : Fragment() {

    private var _binding: FragmentProfileBinding? = null
    private val binding get() = _binding!!

    val viewModel: UserViewModel by viewModels()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentProfileBinding.inflate(inflater, container, false)

        onBackButtonClicked()
        onOrdersLayoutClick()
        onAddressBookClicked()
        onLogOut()
        setUserMobileNo()
        return binding.root
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun setUserMobileNo() {
        val phone = viewModel.getUserPhoneNumber()
        binding.etMob.text = phone.ifBlank { "Signed in" }
    }

    private fun onLogOut() {
        binding.llLogOut.setOnClickListener {
            AlertDialog.Builder(requireContext())
                .setTitle("Log out")
                .setMessage("Do you want to log out?")
                .setCancelable(false)
                .setPositiveButton("Yes") { _, _ ->
                    val appContext = requireContext().applicationContext
                    viewLifecycleOwner.lifecycleScope.launch {
                        viewModel.clearLocalUserData()
                        viewModel.logOutUser()
                        startActivity(Intent(appContext, AuthMainActivity::class.java).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                        })
                        activity?.finish()
                    }
                }
                .setNegativeButton("No") { dialog, _ ->
                    dialog.dismiss()
                }
                .show()
        }
    }

    private fun onAddressBookClicked() {
        binding.llAddress.setOnClickListener {
            val addressLayoutBinding: AddressBookBinding =
                AddressBookBinding.inflate(LayoutInflater.from(requireContext()))
            viewModel.getuserAddress { address ->
                addressLayoutBinding.etAddress.setText(address.orEmpty())
            }
            val alertDialog = AlertDialog.Builder(requireContext())
                .setView(addressLayoutBinding.root)
                .create()
            alertDialog.show()
            addressLayoutBinding.btnEdit.setOnClickListener {
                addressLayoutBinding.tilAddress.isEnabled = true
                addressLayoutBinding.etAddress.isEnabled = true
                addressLayoutBinding.etAddress.requestFocus()
            }
            addressLayoutBinding.btnSave.setOnClickListener {
                val updatedAddress = addressLayoutBinding.etAddress.text?.toString()?.trim().orEmpty()
                if (updatedAddress.isBlank()) {
                    mesg.showtoast(requireContext(), "Please enter a valid address")
                    return@setOnClickListener
                }
                viewModel.saveuserAddress(updatedAddress) { saved ->
                    if (saved) {
                        viewModel.saveAddressstatus()
                        alertDialog.dismiss()
                        mesg.showtoast(requireContext(), "Address updated")
                    } else {
                        mesg.showtoast(requireContext(), "Failed to update address")
                    }
                }
            }
        }
    }

    private fun onOrdersLayoutClick() {
        binding.llOrders.setOnClickListener {
            findNavController().navigate(R.id.action_profileFragment_to_ordersFragment)
        }
    }

    private fun onBackButtonClicked() {
        binding.tbSearchFragment.setNavigationOnClickListener {
            findNavController().navigate(R.id.action_profileFragment_to_HomeFragment)
        }
    }
}