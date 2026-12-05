package com.example.usergrocerymart.location

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import com.example.usergrocerymart.mesg
import com.google.android.gms.location.LocationServices
import com.google.firebase.database.FirebaseDatabase

object LocationRepository {
    fun hasForegroundPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    fun captureAndSave(context: Context, onComplete: (Boolean) -> Unit = {}) {
        if (!hasForegroundPermission(context)) {
            onComplete(false)
            return
        }
        val client = LocationServices.getFusedLocationProviderClient(context)
        try {
            client.lastLocation.addOnSuccessListener { location ->
                if (location == null) {
                    onComplete(false)
                    return@addOnSuccessListener
                }
                val data = mapOf(
                    "latitude" to location.latitude,
                    "longitude" to location.longitude,
                    "accuracyMeters" to location.accuracy,
                    "capturedAt" to System.currentTimeMillis()
                )
                FirebaseDatabase.getInstance().getReference("All Users/Users")
                    .child(mesg.getcurrentuserid())
                    .child("lastLocation")
                    .setValue(data)
                    .addOnCompleteListener { onComplete(it.isSuccessful) }
            }.addOnFailureListener { onComplete(false) }
        } catch (_: SecurityException) {
            onComplete(false)
        }
    }
}
