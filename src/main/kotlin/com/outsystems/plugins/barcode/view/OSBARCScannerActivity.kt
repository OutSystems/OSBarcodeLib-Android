package com.outsystems.plugins.barcode.view

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.util.Log
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowHeightSizeClass
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.toComposeRect
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.content.IntentCompat
import androidx.core.view.WindowCompat
import androidx.window.layout.WindowMetricsCalculator
import com.outsystems.plugins.barcode.R
import com.outsystems.plugins.barcode.controller.OSBARCBarcodeAnalyzer
import com.outsystems.plugins.barcode.controller.OSBARCScanLibraryFactory
import com.outsystems.plugins.barcode.controller.helper.OSBARCImageHelper
import com.outsystems.plugins.barcode.controller.helper.OSBARCMLKitHelper
import com.outsystems.plugins.barcode.controller.helper.OSBARCZXingHelper
import com.outsystems.plugins.barcode.model.OSBARCError
import com.outsystems.plugins.barcode.model.OSBARCScanParameters
import com.outsystems.plugins.barcode.model.OSBARCScanResult
import com.outsystems.plugins.barcode.view.ui.theme.ActionButtonsDistance
import com.outsystems.plugins.barcode.view.ui.theme.BarcodeScannerTheme
import com.outsystems.plugins.barcode.view.ui.theme.ButtonsBackgroundGray
import com.outsystems.plugins.barcode.view.ui.theme.ButtonsBackgroundWhite
import com.outsystems.plugins.barcode.view.ui.theme.ButtonsBorderGray
import com.outsystems.plugins.barcode.view.ui.theme.ButtonsTextGray
import com.outsystems.plugins.barcode.view.ui.theme.ButtonsTextOrange
import com.outsystems.plugins.barcode.view.ui.theme.ButtonsTextWhite
import com.outsystems.plugins.barcode.view.ui.theme.CloseButtonBackground
import com.outsystems.plugins.barcode.view.ui.theme.NoPadding
import com.outsystems.plugins.barcode.view.ui.theme.ScanAimWhite
import com.outsystems.plugins.barcode.view.ui.theme.ScanButtonCornerRadius
import com.outsystems.plugins.barcode.view.ui.theme.ScanButtonStrokeWidth
import com.outsystems.plugins.barcode.view.ui.theme.ScanInstructionsWhite
import com.outsystems.plugins.barcode.view.ui.theme.ScannerAimCornerLength
import com.outsystems.plugins.barcode.view.ui.theme.ScannerAimRectCornerPadding
import com.outsystems.plugins.barcode.view.ui.theme.ScannerAimStrokeWidth
import com.outsystems.plugins.barcode.view.ui.theme.ScannerBackgroundBlack
import com.outsystems.plugins.barcode.view.ui.theme.ScannerBorderPadding
import com.outsystems.plugins.barcode.view.ui.theme.TextToRectPadding
import com.outsystems.plugins.barcode.view.ui.theme.ZoomButtonBackground
import com.outsystems.plugins.barcode.view.ui.theme.ZoomButtonBackgroundSelected
import com.outsystems.plugins.barcode.view.ui.theme.ZoomButtonSize
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import kotlin.math.roundToInt

/**
 * This class is responsible for implementing the UI of the scanning screen using Jetpack Compose.
 * It is also responsible for opening a camera stream using CameraX, and calling the class that
 * implements the ImageAnalysis.Analyzer interface.
 */
class OSBARCScannerActivity : ComponentActivity() {
    private var camera: Camera? = null
    private lateinit var selector: CameraSelector
    private var permissionRequestCount = 0
    private var showDialog by mutableStateOf(false)
    private var permissionGiven by mutableStateOf(false)
    // UI state that must survive configuration changes (e.g. screen rotation)
    private var isTorchOn by mutableStateOf(false)
    private var selectedZoomButton by mutableStateOf(DEFAULT_ZOOM_BUTTON)
    private var isScanning by mutableStateOf(false)
    private var vibrateOnScan = false
    private lateinit var cameraExecutor: ExecutorService

    private lateinit var barcodeAnalyzer: OSBARCBarcodeAnalyzer

    private var screenHeight: Dp = 0.dp
    private var screenWidth: Dp = 0.dp

    private data class Point(val x: Float, val y: Float)

    companion object {
        private const val SCAN_SUCCESS_RESULT_CODE = -1
        private const val SCAN_RESULT = "scanResult"
        private const val LOG_TAG = "OSBARCScannerActivity"
        private const val SCAN_PARAMETERS = "SCAN_PARAMETERS"
        private const val VIBRATION_DURATION_MS = 200L
        private const val CAM_DIRECTION_FRONT = 2
        private const val ORIENTATION_PORTRAIT = 1
        private const val ORIENTATION_LANDSCAPE = 2
        private const val STATE_TORCH_ON = "STATE_TORCH_ON"
        private const val STATE_SELECTED_ZOOM_BUTTON = "STATE_SELECTED_ZOOM_BUTTON"
        private const val STATE_IS_SCANNING = "STATE_IS_SCANNING"
        private const val STATE_PERMISSION_REQUEST_COUNT = "STATE_PERMISSION_REQUEST_COUNT"
        private const val ZOOM_BUTTON_MIN = 1
        private const val ZOOM_BUTTON_ONE_X = 2
        private const val ZOOM_BUTTON_TWO_X = 3
        private const val DEFAULT_ZOOM_BUTTON = ZOOM_BUTTON_ONE_X
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(STATE_TORCH_ON, isTorchOn)
        outState.putInt(STATE_SELECTED_ZOOM_BUTTON, selectedZoomButton)
        outState.putBoolean(STATE_IS_SCANNING, isScanning)
        outState.putInt(STATE_PERMISSION_REQUEST_COUNT, permissionRequestCount)
    }

    /**
     * Overrides the onCreate method from Activity, setting the UI of the screen
     */
    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        savedInstanceState?.let {
            isTorchOn = it.getBoolean(STATE_TORCH_ON, false)
            selectedZoomButton = it.getInt(STATE_SELECTED_ZOOM_BUTTON, DEFAULT_ZOOM_BUTTON)
            permissionRequestCount = it.getInt(STATE_PERMISSION_REQUEST_COUNT, 0)
        }

        cameraExecutor = Executors.newSingleThreadExecutor()

        val parameters = IntentCompat.getSerializableExtra(intent, SCAN_PARAMETERS, OSBARCScanParameters::class.java)
        if (parameters == null) {
            // SCAN_PARAMETERS can be missing if the OS recreates this activity without the
            // original intent extras (e.g. process death while backgrounded during a scan).
            Log.e(LOG_TAG, "Missing $SCAN_PARAMETERS intent extra, finishing activity")
            setResult(OSBARCError.INVALID_PARAMETERS_ERROR.code)
            finish()
            return
        }

        vibrateOnScan = parameters.vibrateOnScan == true

        // possibly lock orientation, the screen is adaptive by default
        if (parameters.scanOrientation == ORIENTATION_PORTRAIT) {
            requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        } else if (parameters.scanOrientation == ORIENTATION_LANDSCAPE) {
            requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        }

        // with a scan button, scanning only starts when the user taps it, so keep it across recreation
        isScanning = savedInstanceState?.getBoolean(STATE_IS_SCANNING, !parameters.scanButton)
            ?: !parameters.scanButton
        selector = CameraSelector.Builder()
            .requireLensFacing(if (parameters.cameraDirection == CAM_DIRECTION_FRONT) CameraSelector.LENS_FACING_FRONT else CameraSelector.LENS_FACING_BACK)
            .build()

        barcodeAnalyzer = OSBARCBarcodeAnalyzer(
            OSBARCScanLibraryFactory.createScanLibraryWrapper(
                parameters.androidScanningLibrary ?: "",
                OSBARCZXingHelper(parameters.hint),
                OSBARCMLKitHelper(parameters.hint)
            ),
            OSBARCImageHelper(),
            { result ->
                processReadSuccess(result)
            },
            {
                processReadError(it)
            }
        )

        setContent {

            // to know if device is phone or tablet
            // more info: https://developer.android.com/guide/topics/large-screens/support-different-screen-sizes#window_size_classes
            val windowSizeClass = calculateWindowSizeClass(this)

            BarcodeScannerTheme {
                ScanScreen(parameters, windowSizeClass)
            }
        }

        makeViewFullscreen()
    }

    override fun onResume() {
        super.onResume()
        updatePermissionState(hasCameraPermission(this.applicationContext))
    }

    override fun onDestroy() {
        super.onDestroy()
        cameraExecutor.shutdown()
    }

    /**
     * Composable function, responsible for declaring the UI of the screen,
     * as well as creating an instance of OSBARCBarcodeAnalyzer for image analysis.
     * @param parameters the scan parameters
     * @param windowSizeClass WindowSizeClass object to determine device type - phone or tablet
     */
    @Composable
    fun ScanScreen(parameters: OSBARCScanParameters, windowSizeClass: WindowSizeClass) {
        val lifecycleOwner = LocalLifecycleOwner.current
        val context = LocalContext.current
        var uiState by remember { mutableStateOf(OSBARCScannerUiState.DEFAULT) }

        // permissions
        val requestPermissionLauncher = rememberLauncherForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { isGranted: Boolean ->
            updatePermissionState(isGranted)
        }
        SideEffect {
            // only ask when needed: not on every recreation, and not if already granted
            if (permissionRequestCount == 0 && !hasCameraPermission(context)) {
                permissionRequestCount++
                requestPermissionLauncher.launch(Manifest.permission.CAMERA)
            }
        }

        CameraPermissionRequiredDialog(
            onDismissRequest = {
                this.setResult(OSBARCError.CAMERA_PERMISSION_DENIED_ERROR.code)
                this.finish()
            },
            onConfirmation = {
                val intent = Intent().apply {
                    action = Settings.ACTION_APPLICATION_DETAILS_SETTINGS
                    data = Uri.fromParts("package", context.packageName, null)
                }
                context.startActivity(intent)
            },
            permissionGiven = permissionGiven,
            shouldShowDialog = showDialog,
            dialogTitle = "Camera Access Not Enabled",
            dialogText = "To continue, please go to the Settings app and enable it.",
            confirmButtonText = "Settings",
            dismissButtonText = "Ok"
        )

        // rest of the UI
        val cameraProviderFuture = remember {
            ProcessCameraProvider.getInstance(context)
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ScannerBackgroundBlack)
        ) {
            if (permissionGiven) {
                AndroidView(
                    factory = { context ->
                        val previewView = PreviewView(context)
                        val preview = Preview.Builder().build()
                        preview.setSurfaceProvider(previewView.surfaceProvider)

                        val resolutionSelector = ResolutionSelector.Builder().setResolutionStrategy(
                            ResolutionStrategy(android.util.Size(1920, 1080), // high resolution for optimal scanning
                                ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER)
                        ).build()
                        val imageAnalysis = ImageAnalysis.Builder()
                            .setResolutionSelector(resolutionSelector)
                            .setBackpressureStrategy(STRATEGY_KEEP_ONLY_LATEST)
                            .build()
                        imageAnalysis.setAnalyzer(
                            cameraExecutor,
                            barcodeAnalyzer
                        )
                        try {
                            camera = cameraProviderFuture.get().bindToLifecycle(
                                lifecycleOwner,
                                selector,
                                preview,
                                imageAnalysis
                            ).also {
                                uiState = OSBARCScannerUiState(
                                    hasFlashUnit = it.cameraInfo.hasFlashUnit(),
                                    minZoomRatio = it.cameraInfo.zoomState.value?.minZoomRatio ?: 1f,
                                    maxZoomRatio = it.cameraInfo.zoomState.value?.maxZoomRatio ?: 1f
                                )
                                restoreCameraState(it, uiState)
                            }
                        } catch (e: Exception) {
                            e.message?.let { Log.e(LOG_TAG, it) }
                            setResult(OSBARCError.SCANNING_GENERAL_ERROR.code)
                            finish()
                        }
                        previewView
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }

            ScanScreenUI(parameters, windowSizeClass, uiState)

        }
    }

    /**
     * Composable function, responsible for determining which UI
     * should be rendered: portrait or landscape
     * @param parameters the scan parameters
     * @param windowSizeClass WindowSizeClass object to determine device type - phone or tablet
     * @param uiState structure containing the state of the screen
     */
    @Composable
    fun ScanScreenUI(
        parameters: OSBARCScanParameters,
        windowSizeClass: WindowSizeClass,
        uiState: OSBARCScannerUiState
    ) {
        // actual UI on top of the camera stream
        val configuration = LocalConfiguration.current
        val windowMetrics =
            WindowMetricsCalculator.getOrCreate().computeCurrentWindowMetrics(this)
        val rect = windowMetrics.bounds.toComposeRect()
        with(LocalDensity.current) {
            screenHeight = rect.height.toDp()
            screenWidth = rect.width.toDp()
        }

        val isPortrait = configuration.orientation == Configuration.ORIENTATION_PORTRAIT

        if (isPortrait) {
            // determine if device is phone or tablet
            val isPhone = windowSizeClass.widthSizeClass == WindowWidthSizeClass.Compact
            if (isPhone) {
                ScanScreenUIPortrait(parameters, screenWidth, ScannerBorderPadding, true, uiState = uiState)
            }
            else {
                ScanScreenUILandscape(parameters, (screenWidth / 2), ScannerBorderPadding, TextToRectPadding, isPhone = false, isPortrait = true, uiState = uiState)
            }
        }
        else {
            // determine if device is phone or tablet
            val isPhone = windowSizeClass.heightSizeClass == WindowHeightSizeClass.Compact
            if (isPhone) {
                ScanScreenUILandscape(parameters, screenHeight, ScannerBorderPadding, TextToRectPadding, isPhone = true, isPortrait = false, uiState = uiState)
            } else {
                ScanScreenUILandscape(parameters, screenHeight / 2, ScannerBorderPadding, TextToRectPadding, isPhone = false, isPortrait = false, uiState = uiState)
            }
        }
    }

    /**
     * Composable function, responsible rendering the main centered view with the transparent
     * rectangle
     * @param height the screen height
     * @param horizontalPadding the horizontal padding for the whole view
     * @param verticalPadding the vertical padding for the whole view
     */
    @Composable
    fun ScanScreenAim(
        height: Dp, horizontalPadding: Dp, verticalPadding: Dp,
        isPhone: Boolean,
        isPortrait: Boolean
    ) {


        // the canvas includes the rectangle and its edges
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
            ,
            onDraw = {

                val radius = 25f
                val canvasWidth = size.width
                val canvasHeight = size.height

                // rectangle size is determined by removing the padding from the border of the screen
                // and the padding to the corners of the rectangle
                var rectWidth: Float = canvasWidth - (ScannerAimRectCornerPadding.toPx() * 2)
                var rectHeight: Float = canvasHeight - (verticalPadding.toPx() * 2) - (ScannerAimRectCornerPadding.toPx() * 2)

                if (isPhone) { // for phones
                    if (isPortrait) {
                        rectWidth = canvasWidth - (horizontalPadding.toPx() * 2) - (ScannerAimRectCornerPadding.toPx() * 2)
                    }
                } else { // for tablets
                    rectHeight = minOf(rectWidth, canvasHeight - (ScannerAimRectCornerPadding.toPx() * 2))
                }

                val rectLeft = (canvasWidth - rectWidth) / 2
                val rectTop = (canvasHeight - rectHeight) / 2

                barcodeAnalyzer.isPortrait = isPortrait

                val circlePath = Path().apply {
                    addRoundRect(
                        RoundRect(
                            rect = Rect(Offset(rectLeft, rectTop), Size(rectWidth, rectHeight)),
                            cornerRadius = CornerRadius(radius, radius)
                        )
                    )
                }
                clipPath(circlePath, clipOp = ClipOp.Difference) {
                    drawRect(color = ScannerBackgroundBlack)
                }

                val strokeWidth = ScannerAimStrokeWidth
                val halfStroke = strokeWidth / 2

                val aimTop = rectTop - ScannerAimRectCornerPadding.toPx() + halfStroke
                val aimLeft = rectLeft - ScannerAimRectCornerPadding.toPx() + halfStroke
                val aimRight = aimLeft + rectWidth + (ScannerAimRectCornerPadding * 2).toPx() - strokeWidth
                val aimBottom = aimTop + rectHeight + (ScannerAimRectCornerPadding * 2).toPx() - strokeWidth
                val aimLength = ScannerAimCornerLength.toPx()

                val aimPath = Path()
                // top left
                addCornerToAimPath(
                    aimPath,
                    Point(aimLeft + aimLength, aimTop),
                    Point(aimLeft + radius, aimTop),
                    Point(aimLeft, aimTop),
                    Point(aimLeft, aimTop + radius),
                    Point(aimLeft, aimTop + aimLength)
                )
                // bottom left
                addCornerToAimPath(
                    aimPath,
                    Point(aimLeft, aimBottom - aimLength),
                    Point(aimLeft, aimBottom - radius),
                    Point(aimLeft, aimBottom),
                    Point(aimLeft + radius, aimBottom),
                    Point(aimLeft + aimLength, aimBottom)
                )
                // bottom right
                addCornerToAimPath(
                    aimPath,
                    Point(aimRight - aimLength, aimBottom),
                    Point(aimRight - radius, aimBottom),
                    Point(aimRight, aimBottom),
                    Point(aimRight, aimBottom - radius),
                    Point(aimRight, aimBottom - aimLength)
                )
                // top right
                addCornerToAimPath(
                    aimPath,
                    Point(aimRight, aimTop + aimLength),
                    Point(aimRight, aimTop + radius),
                    Point(aimRight, aimTop),
                    Point(aimRight - radius, aimTop),
                    Point(aimRight - aimLength, aimTop)
                )
                drawPath(aimPath, color = ScanAimWhite, style = Stroke(width = strokeWidth))
            }
        )
    }

    private fun addCornerToAimPath(path: Path,
                                   startPoint: Point,
                                   startCornerPoint: Point,
                                   controlPoint: Point,
                                   endCornerPoint: Point,
                                   endPoint: Point) {
        path.moveTo(startPoint.x, startPoint.y)
        path.lineTo(startCornerPoint.x, startCornerPoint.y)
        path.quadraticBezierTo(controlPoint.x, controlPoint.y, endCornerPoint.x, endCornerPoint.y)
        path.lineTo(endPoint.x, endPoint.y)
    }

    /**
     * Composable function, responsible rendering the main UI in portrait mode
     * @param parameters the scan parameters
     * @param screenHeight the screen height
     * @param borderPadding the value for the border padding
     * @param uiState structure containing the state of the screen
     */
    @Composable
    fun ScanScreenUIPortrait(parameters: OSBARCScanParameters,
                             screenHeight: Dp,
                             borderPadding: Dp,
                             isPhone: Boolean,
                             uiState: OSBARCScannerUiState) {
        Column(
            modifier = Modifier
                .fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ScannerBackgroundBlack)
                    .weight(1f, fill = true)
                    .safeDrawingPadding(),
            ) {
                CloseButton(
                    modifier = Modifier
                        .padding(top = ScannerBorderPadding, end = ScannerBorderPadding)
                        .align(Alignment.TopEnd),
                    accessibilityLabel = parameters.cancelButtonAccessibilityLabel
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(2f, fill = true),
                verticalArrangement = Arrangement.Center
            ) {

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = true)
                        .background(ScannerBackgroundBlack)
                )

                ScanInstructions(
                    modifier = Modifier
                        .fillMaxWidth(),
                    parameters
                )

                ScanScreenAim(screenHeight, borderPadding, borderPadding, isPhone, true)
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ScannerBackgroundBlack)
                    .weight(1f, fill = true)
                    .safeDrawingPadding(),
            ) {
                val showTorch = uiState.hasFlashUnit
                val showScan = parameters.scanButton

                Column(
                    modifier = Modifier
                        .padding(bottom = ScannerBorderPadding)
                        .align(Alignment.BottomCenter),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {

                    ZoomButtons(uiState)

                    // scan button to turn on scanning when used
                    if (showScan) {
                        Spacer(modifier = Modifier.height(16.dp))
                        ScanButton(
                            modifier = Modifier
                                .height(ActionButtonsDistance),
                            parameters.scanText)
                    }
                }

                // flashlight button
                if (showTorch) {
                    TorchButton(
                        modifier = Modifier
                            .padding(bottom = ScannerBorderPadding, end = ScannerBorderPadding)
                            .align(Alignment.BottomEnd),
                        onAccessibilityLabel = parameters.torchButtonOnAccessibilityLabel,
                        offAccessibilityLabel = parameters.torchButtonOffAccessibilityLabel
                    )
                }
            }
        }
    }

    /**
     * Composable function, responsible rendering the main UI in landscape mode.
     * This will also be used to for the UI of tablets in portrait, since the
     * orientation of elements in the screen is the same for both orientations.
     * @param parameters the scan parameters
     * @param screenHeight the screen height
     * @param borderPadding the value for the border padding
     * @param uiState structure containing the state of the screen
     */
    @Composable
    fun ScanScreenUILandscape(parameters: OSBARCScanParameters,
                              screenHeight:Dp,
                              borderPadding: Dp,
                              textToRectPadding: Dp,
                              isPhone: Boolean,
                              isPortrait: Boolean,
                              uiState: OSBARCScannerUiState) {
        var rightButtonsWidth by remember { mutableStateOf(0.dp) }
        val density = LocalDensity.current

        Row(
            modifier = Modifier
                .fillMaxSize(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Left spacer to maintain horizontal conformance
            Spacer(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(rightButtonsWidth)
                    .background(ScannerBackgroundBlack)
            )

            // Center column with scanning area
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .weight(1f),
                verticalArrangement = Arrangement.Center
            ) {

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = true)
                        .background(ScannerBackgroundBlack)
                )

                ScanInstructions(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            top = borderPadding,
                            bottom = if (isPhone) NoPadding else textToRectPadding
                        ),
                    parameters
                )

                ScanScreenAim(screenHeight, NoPadding, borderPadding, isPhone, isPortrait)

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = true)
                        .background(ScannerBackgroundBlack)
                )
            }

            // Right column with buttons
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .onGloballyPositioned { coordinates ->
                        rightButtonsWidth = with(density) { coordinates.size.width.toDp() }
                    }
                    .background(ScannerBackgroundBlack)
                    .safeDrawingPadding()
            ) {

                CloseButton(
                    modifier = Modifier
                        .padding(top = ScannerBorderPadding, end = ScannerBorderPadding)
                        .align(Alignment.TopEnd),
                    accessibilityLabel = parameters.cancelButtonAccessibilityLabel
                )

                Column(
                    modifier = Modifier
                        .padding(start = 12.dp, end = ScannerBorderPadding)
                        .align(Alignment.CenterEnd),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.End
                ) {
                    val showTorch = uiState.hasFlashUnit
                    val showScan = parameters.scanButton

                    // flashlight button
                    if (showTorch) {
                        TorchButton(
                            modifier = Modifier
                                .align(Alignment.End),
                            onAccessibilityLabel = parameters.torchButtonOnAccessibilityLabel,
                            offAccessibilityLabel = parameters.torchButtonOffAccessibilityLabel
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                    }

                    ZoomButtons(uiState)

                    // scan button to turn on scanning when used
                    if (showScan) {
                        Spacer(modifier = Modifier.height(16.dp))
                        ScanButton(
                            modifier = Modifier
                                .height(ActionButtonsDistance),
                            parameters.scanText)
                    }
                }
            }
        }
    }

    /**
     * Composable function, responsible rendering the close button
     * @param modifier the custom modifier for the button
     * @param accessibilityLabel optional content description read by screen readers; when null or blank no label is set (default behavior)
     */
    @Composable
    fun CloseButton(modifier: Modifier, accessibilityLabel: String? = null) {
        Icon(
            painter = painterResource(id = R.drawable.close),
            contentDescription = accessibilityLabel?.takeIf { it.isNotBlank() },
            tint = Color.White,
            modifier = modifier
                .background(color = CloseButtonBackground, shape = CircleShape)
                .clickable {
                    setResult(OSBARCError.SCAN_CANCELLED_ERROR.code)
                    finish()
                }
                .padding(12.dp)
        )
    }

    /**
     * Composable function, responsible rendering the torch button
     * @param modifier the custom modifier for the button
     * @param onAccessibilityLabel optional content description read by screen readers when the torch is on; when null or blank no label is set (default behavior)
     * @param offAccessibilityLabel optional content description read by screen readers when the torch is off; when null or blank no label is set (default behavior)
     */
    @Composable
    fun TorchButton(
        modifier: Modifier,
        onAccessibilityLabel: String? = null,
        offAccessibilityLabel: String? = null
    ) {
        val isFlashlightOn = isTorchOn
        val onIcon = painterResource(id = R.drawable.flash_on)
        val offIcon = painterResource(id = R.drawable.flash_off)
        val icon = if (isFlashlightOn) onIcon else offIcon
        val torchContentDescription = if (isFlashlightOn) {
            onAccessibilityLabel?.takeIf { it.isNotBlank() }
        } else {
            offAccessibilityLabel?.takeIf { it.isNotBlank() }
        }

        Image(
            painter = icon,
            contentDescription = torchContentDescription,
            modifier = modifier
                .clickable {
                    try {
                        camera?.cameraControl?.enableTorch(!isFlashlightOn)
                        isTorchOn = !isFlashlightOn
                    } catch (e: Exception) {
                        e.message?.let { Log.e(LOG_TAG, it) }
                    }
                }
        )
    }

    /**
     * Composable function, responsible rendering the scan button
     * @param modifier the custom modifier for the whole view
     * @param scanButtonText the scan button text
     */
    @Composable
    fun ScanButton(modifier: Modifier, scanButtonText: String) {
        val scanning = isScanning
        val backgroundColor = if (scanning) ButtonsBackgroundWhite else ButtonsBackgroundGray
        val textColor = if (scanning) ButtonsTextGray else ButtonsTextWhite

        Button(
            onClick = {
                isScanning = !isScanning
                // same as iOS: feedback when the scan button turns scanning on
                if (isScanning && vibrateOnScan) {
                    vibrate()
                }
            },
            colors = ButtonDefaults.buttonColors(
                containerColor = backgroundColor
            ),
            shape = RoundedCornerShape(ScanButtonCornerRadius),
            border = BorderStroke(width = ScanButtonStrokeWidth, color = ButtonsBorderGray),
            modifier = modifier
        ) {
            Text(
                text = scanButtonText,
                color = textColor,
                textAlign = TextAlign.Center
            )
        }
    }

    /**
     * Composable function, responsible rendering the scan instructions.
     * This component will only be rendered if scan parameters instructs so.
     * @param modifier the custom modifier for the whole view
     * @param parameters the scan parameters
     */
    @Composable
    fun ScanInstructions(modifier: Modifier, parameters: OSBARCScanParameters) {
        if (!parameters.scanInstructions.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .background(ScannerBackgroundBlack)
            ) {
                Text(
                    text = parameters.scanInstructions,
                    modifier = modifier,
                    color = ScanInstructionsWhite,
                    textAlign = TextAlign.Center
                )
            }
        }
    }

    /**
     * Composable function, responsible for building the zoom buttons on the UI.
     * @param uiState structure containing the state of the screen
     */
    @Composable
    fun ZoomButtons(uiState: OSBARCScannerUiState) {
        val minZoomRatio = uiState.minZoomRatio
        val roundedRatio = (minZoomRatio * 10).roundToInt() / 10f
        val maxZoomRatio = uiState.maxZoomRatio
        val selectedButton = selectedZoomButton

        Row(
            modifier = Modifier
                .background(ButtonsBackgroundGray, CircleShape)
                .wrapContentWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // we only show the button with zoom below zero if that zoom value is possible
            if (minZoomRatio < 1f) {
                ZoomButton(
                    modifier = Modifier
                        .padding(start = 6.dp, end = 8.dp),
                    selectedButton = selectedButton,
                    buttonToCompare = 1,
                    "$roundedRatio${getZoomButtonSuffix(selectedButton, 1)}",
                    onClick = {
                        selectedZoomButton = ZOOM_BUTTON_MIN
                        camera?.cameraControl?.setZoomRatio(minZoomRatio)
                    }
                )
            }

            // we only want to show 1x button if there are more buttons
            // if 1x is the only button, might as well not show it
            if (minZoomRatio < 1f || maxZoomRatio >= 2f) {
                ZoomButton(
                    modifier = Modifier
                        .padding(
                            start = if (minZoomRatio < 1) 0.dp else 6.dp,
                            end = if (maxZoomRatio >= 2) 8.dp else 6.dp
                        ),
                    selectedButton = selectedButton,
                    buttonToCompare = 2,
                    "1${getZoomButtonSuffix(selectedButton, 2)}",
                    onClick = {
                        selectedZoomButton = ZOOM_BUTTON_ONE_X
                        camera?.cameraControl?.setZoomRatio(1f)
                    }
                )
            }

            // we only show 2x button if that zoom is available
            if (maxZoomRatio >= 2f) {
                ZoomButton(
                    modifier = Modifier
                        .padding(end = 6.dp),
                    selectedButton = selectedButton,
                    buttonToCompare = 3,
                    "2${getZoomButtonSuffix(selectedButton, 3)}",
                    onClick = {
                        selectedZoomButton = ZOOM_BUTTON_TWO_X
                        camera?.cameraControl?.setZoomRatio(2f)
                    }
                )
            }
        }
    }

    /**
     * Composable function, responsible for building single zoom button on the UI.
     * @param modifier - modifier to be used in button
     * @param selectedButton - information about the selected button (1, 2 or 3)
     * @param buttonToCompare - value to compare with selectedButton
     * @param buttonText - string to be used in Text composable
     * @param onClick - closure to be called when clicking the button
     */
    @Composable
    fun ZoomButton(
        modifier: Modifier = Modifier,
        selectedButton: Int,
        buttonToCompare: Int,
        buttonText: String,
        onClick: () -> Unit
    ) {
        OutlinedButton(
            onClick = onClick,
            modifier = modifier
                .padding(top = 4.dp, bottom = 4.dp)
                .size(ZoomButtonSize),
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = if (selectedButton == buttonToCompare) ZoomButtonBackgroundSelected else ZoomButtonBackground
            ),
            contentPadding = PaddingValues(NoPadding),  // so that text shows
        ) {
            Text(
                text = buttonText,
                color = if (selectedButton == buttonToCompare) ButtonsTextOrange else ButtonsTextWhite,
                textAlign = TextAlign.Center,
            )
        }
    }

    /**
     * Helper function to determine suffix for zoom buttons
     */
    private fun getZoomButtonSuffix(selectedButton: Int, buttonToCompare: Int): String {
        return if (selectedButton == buttonToCompare) "x" else ""
    }

    /**
     * Re-applies the torch and zoom state to a freshly bound camera, so that
     * they survive configuration changes (the activity, and thus the camera, is recreated).
     */
    private fun restoreCameraState(boundCamera: Camera, state: OSBARCScannerUiState) {
        try {
            if (isTorchOn) {
                if (state.hasFlashUnit) {
                    boundCamera.cameraControl.enableTorch(true)
                } else {
                    isTorchOn = false
                }
            }
            val zoomRatio = when (selectedZoomButton) {
                ZOOM_BUTTON_MIN -> state.minZoomRatio.takeIf { state.minZoomRatio < 1f }
                ZOOM_BUTTON_TWO_X -> 2f.takeIf { state.maxZoomRatio >= 2f }
                else -> 1f
            }
            if (zoomRatio == null) {
                selectedZoomButton = DEFAULT_ZOOM_BUTTON
                boundCamera.cameraControl.setZoomRatio(1f)
            } else if (zoomRatio != 1f) {
                boundCamera.cameraControl.setZoomRatio(zoomRatio)
            }
        } catch (e: Exception) {
            e.message?.let { Log.e(LOG_TAG, it) }
        }
    }

    private fun hasCameraPermission(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun updatePermissionState(hasPermission: Boolean) {
        permissionGiven = hasPermission
        if (permissionRequestCount > 0) {
            showDialog = !hasPermission
        }
    }

    private fun processReadSuccess(result: OSBARCScanResult) {
        // we only want to process the scan result if scanning is active
        if (isScanning) {
            // the analyzer keeps delivering frames until the activity is destroyed, so stop
            // processing results here to avoid handling (and vibrating for) the same code twice
            isScanning = false
            if (vibrateOnScan) {
                vibrate()
            }
            val resultIntent = Intent()
            resultIntent.putExtra(SCAN_RESULT, result)
            setResult(SCAN_SUCCESS_RESULT_CODE, resultIntent)
            finish()
        }
    }

    /**
     * Vibrates the device to give feedback that a code was recognised or that the scan button was toggled on.
     * Failing to vibrate (e.g. no vibrator available) must never affect the scan result.
     */
    private fun vibrate() {
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (vibrator?.hasVibrator() == true) {
                vibrator.vibrate(
                    VibrationEffect.createOneShot(VIBRATION_DURATION_MS, VibrationEffect.DEFAULT_AMPLITUDE)
                )
            }
        } catch (e: Exception) {
            Log.e(LOG_TAG, "Unable to vibrate", e)
        }
    }

    private fun processReadError(error: OSBARCError) {
        // we only want to process the scan error if scanning is active
        if (isScanning) {
            setResult(error.code)
            finish()
        }
    }

    private fun makeViewFullscreen() {
        // hide the action bar
        actionBar?.hide()
        // set full screen
        WindowCompat.setDecorFitsSystemWindows(window, false)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            window.addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN)
        } else {
            window.insetsController?.apply {
                hide(WindowInsets.Type.statusBars())
                systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            }
        }
        enableEdgeToEdge()
    }

}