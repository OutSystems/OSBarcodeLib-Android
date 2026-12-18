package com.outsystems.plugins.barcode.model

import java.io.Serializable
import com.google.gson.annotations.SerializedName

/**
 * Data class that represents the object with the scan parameters.
 */
data class OSBARCScanParameters(
    @SerializedName("scanInstructions") val scanInstructions: String?,
    @SerializedName("cameraDirection") val cameraDirection: Int?,
    @SerializedName("scanOrientation") val scanOrientation: Int?,
    @SerializedName("scanButton") val scanButton: Boolean,
    @SerializedName("scanText") val scanText: String,
    @SerializedName("hint") val hint: OSBARCScannerHint?,
    @SerializedName("androidScanningLibrary") val androidScanningLibrary: String?,
    @SerializedName("cancelButtonAccessibilityLabel") val cancelButtonAccessibilityLabel: String? = null,
    @SerializedName("torchButtonOnAccessibilityLabel") val torchButtonOnAccessibilityLabel: String? = null,
    @SerializedName("torchButtonOffAccessibilityLabel") val torchButtonOffAccessibilityLabel: String? = null,
    // nullable so that a missing value (e.g. when deserialized from JSON by Gson, which skips Kotlin defaults) behaves as the default (false)
    @SerializedName("vibrateOnScan") val vibrateOnScan: Boolean? = false
) : Serializable