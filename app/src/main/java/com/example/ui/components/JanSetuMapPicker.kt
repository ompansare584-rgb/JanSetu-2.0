package com.example.ui.components

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.location.Address
import android.location.Geocoder
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.Complaint
import com.example.model.ComplaintCategory
import com.example.model.IssueCluster
import com.example.model.PriorityLevel
import com.example.ui.theme.BlueTint
import com.example.ui.theme.BorderLight
import com.example.ui.theme.CardBg
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DeepBlue
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.SlateTint
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TealAccent
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.janSetuTextFieldColors
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.coroutines.resume

data class CivicLandmark(
    val name: String,
    val ward: String,
    val latitude: Double,
    val longitude: Double,
    val description: String
)

val POPULAR_CIVIC_LANDMARKS = listOf(
    CivicLandmark(
        name = "Central Bus Stand Road",
        ward = "Ward 7 - Central",
        latitude = 18.5204,
        longitude = 73.8567,
        description = "Central municipal transit corridor"
    ),
    CivicLandmark(
        name = "Market Square Main Road",
        ward = "Ward 12 - East",
        latitude = 18.5314,
        longitude = 73.8446,
        description = "Market and residential avenue"
    ),
    CivicLandmark(
        name = "Civic Center & Municipal Gate",
        ward = "Ward 1 - Head Office",
        latitude = 18.5167,
        longitude = 73.8562,
        description = "City administrative zone"
    ),
    CivicLandmark(
        name = "Civil Hospital Chowk",
        ward = "Ward 4 - Health Zone",
        latitude = 18.5280,
        longitude = 73.8740,
        description = "Emergency route & junction"
    ),
    CivicLandmark(
        name = "Lake View Colony Main Drain",
        ward = "Ward 9 - South Zone",
        latitude = 18.5089,
        longitude = 73.8340,
        description = "Drainage & water works"
    ),
    CivicLandmark(
        name = "Industrial Estate Sector 3",
        ward = "Ward 15 - North",
        latitude = 18.5360,
        longitude = 73.8680,
        description = "Industrial & civic utility zone"
    )
)

private suspend fun reverseGeocodeAwait(geocoder: Geocoder, lat: Double, lng: Double): List<Address>? =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        suspendCancellableCoroutine { cont ->
            try {
                geocoder.getFromLocation(lat, lng, 1) { addresses ->
                    if (cont.isActive) cont.resume(addresses)
                }
            } catch (_: Exception) {
                if (cont.isActive) cont.resume(null)
            }
        }
    } else {
        withContext(Dispatchers.IO) {
            try {
                @Suppress("DEPRECATION")
                geocoder.getFromLocation(lat, lng, 1)
            } catch (_: Exception) {
                null
            }
        }
    }

private suspend fun forwardGeocodeAwait(geocoder: Geocoder, query: String): List<Address>? =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        suspendCancellableCoroutine { cont ->
            try {
                geocoder.getFromLocationName(query, 1) { addresses ->
                    if (cont.isActive) cont.resume(addresses)
                }
            } catch (_: Exception) {
                if (cont.isActive) cont.resume(null)
            }
        }
    } else {
        withContext(Dispatchers.IO) {
            try {
                @Suppress("DEPRECATION")
                geocoder.getFromLocationName(query, 1)
            } catch (_: Exception) {
                null
            }
        }
    }

@SuppressLint("MissingPermission")
@Composable
fun JanSetuMapPicker(
    locality: String,
    ward: String,
    latitude: Double?,
    longitude: Double?,
    onLocationSelected: (newLocality: String, newWard: String, lat: Double, lng: Double) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var currentLat by remember(latitude) { mutableDoubleStateOf(latitude ?: 18.5204) }
    var currentLng by remember(longitude) { mutableDoubleStateOf(longitude ?: 73.8567) }
    var isLocating by remember { mutableStateOf(false) }
    var addressSearch by remember { mutableStateOf("") }
    var selectedLandmarkName by remember { mutableStateOf<String?>(null) }

    var pinNormX by remember { mutableFloatStateOf(0.5f) }
    var pinNormY by remember { mutableFloatStateOf(0.48f) }

    val pulseAnim = remember { Animatable(1f) }
    LaunchedEffect(Unit) {
        pulseAnim.animateTo(
            targetValue = 1.35f,
            animationSpec = infiniteRepeatable(
                animation = tween(1200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            )
        )
    }

    fun openInGoogleMaps() {
        val uriStr = "geo:$currentLat,$currentLng?q=$currentLat,$currentLng(Civic+Complaint+Location)"
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(uriStr))
        intent.setPackage("com.google.android.apps.maps")
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            val webIntent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://www.google.com/maps/search/?api=1&query=$currentLat,$currentLng")
            )
            try {
                context.startActivity(webIntent)
            } catch (_: Exception) {
                Toast.makeText(context, "Could not open Google Maps", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun reverseGeocodeAndNotify(lat: Double, lng: Double, preferredWard: String? = null) {
        coroutineScope.launch {
            val addresses = reverseGeocodeAwait(Geocoder(context, Locale.getDefault()), lat, lng)
            val resolvedAddress = if (!addresses.isNullOrEmpty()) {
                val addr = addresses[0]
                val street = addr.thoroughfare ?: addr.subLocality ?: addr.locality
                val feature = addr.featureName
                listOfNotNull(feature, street, addr.locality).distinct().joinToString(", ")
            } else null

            val finalLocality = resolvedAddress?.ifBlank { null }
                ?: if (locality.isNotBlank()) locality else "Central Municipal Zone"
            val finalWard = preferredWard ?: if (ward.isNotBlank()) ward else "Ward 7 - Central"

            onLocationSelected(finalLocality, finalWard, lat, lng)
        }
    }

    fun fetchGpsLocation() {
        isLocating = true
        try {
            val fusedClient = LocationServices.getFusedLocationProviderClient(context)
            fusedClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
                .addOnSuccessListener { loc ->
                    isLocating = false
                    if (loc != null) {
                        currentLat = loc.latitude
                        currentLng = loc.longitude
                        pinNormX = 0.5f
                        pinNormY = 0.5f
                        reverseGeocodeAndNotify(loc.latitude, loc.longitude)
                        Toast.makeText(context, "GPS Location Updated", Toast.LENGTH_SHORT).show()
                    } else {
                        fusedClient.lastLocation.addOnSuccessListener { lastLoc ->
                            if (lastLoc != null) {
                                currentLat = lastLoc.latitude
                                currentLng = lastLoc.longitude
                                reverseGeocodeAndNotify(lastLoc.latitude, lastLoc.longitude)
                                Toast.makeText(context, "GPS Location Updated", Toast.LENGTH_SHORT).show()
                            } else {
                                currentLat = 18.5204
                                currentLng = 73.8567
                                reverseGeocodeAndNotify(18.5204, 73.8567)
                                Toast.makeText(context, "Location set to Central Municipal Zone", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                }.addOnFailureListener {
                    isLocating = false
                    Toast.makeText(context, "Unable to read GPS signal. Tap map to pin.", Toast.LENGTH_SHORT).show()
                }
        } catch (_: Exception) {
            isLocating = false
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            fetchGpsLocation()
        } else {
            Toast.makeText(context, "Location permission denied. You can tap on map to pick.", Toast.LENGTH_SHORT).show()
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = addressSearch,
                onValueChange = { addressSearch = it },
                placeholder = {
                    Text(
                        text = "Search address or landmark...",
                        fontSize = 12.sp,
                        color = TextSecondary
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                colors = janSetuTextFieldColors(),
                modifier = Modifier
                    .weight(1f)
                    .testTag("map_search_input")
            )

            Button(
                onClick = {
                    if (addressSearch.isNotBlank()) {
                        coroutineScope.launch {
                            val matches = forwardGeocodeAwait(Geocoder(context, Locale.getDefault()), addressSearch)
                            if (!matches.isNullOrEmpty()) {
                                val match = matches[0]
                                currentLat = match.latitude
                                currentLng = match.longitude
                                onLocationSelected(addressSearch, ward.ifBlank { "Ward 7 - Central" }, match.latitude, match.longitude)
                                Toast.makeText(context, "Pinned to: $addressSearch", Toast.LENGTH_SHORT).show()
                            } else {
                                val found = POPULAR_CIVIC_LANDMARKS.find {
                                    it.name.contains(addressSearch, ignoreCase = true)
                                }
                                if (found != null) {
                                    currentLat = found.latitude
                                    currentLng = found.longitude
                                    selectedLandmarkName = found.name
                                    onLocationSelected(found.name, found.ward, found.latitude, found.longitude)
                                } else {
                                    onLocationSelected(addressSearch, ward.ifBlank { "Ward 7 - Central" }, currentLat, currentLng)
                                    Toast.makeText(context, "Location updated", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("btn_pin_address")
            ) {
                Text("Pin", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(bottom = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            POPULAR_CIVIC_LANDMARKS.forEach { landmark ->
                val isSelected = selectedLandmarkName == landmark.name ||
                    (locality.isNotBlank() && locality.contains(landmark.name, ignoreCase = true))

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = if (isSelected) BlueTint else Color.White,
                    border = BorderStroke(1.dp, if (isSelected) PrimaryBlue else BorderLight),
                    modifier = Modifier.clickable {
                        selectedLandmarkName = landmark.name
                        currentLat = landmark.latitude
                        currentLng = landmark.longitude
                        pinNormX = 0.5f
                        pinNormY = 0.5f
                        onLocationSelected(landmark.name, landmark.ward, landmark.latitude, landmark.longitude)
                    }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Place,
                            contentDescription = null,
                            tint = if (isSelected) PrimaryBlue else TextSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = landmark.name.take(24) + if (landmark.name.length > 24) "..." else "",
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) PrimaryBlue else TextPrimary
                        )
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .clip(RoundedCornerShape(14.dp))
                .border(1.dp, BorderLight, RoundedCornerShape(14.dp))
                .testTag("interactive_map_canvas")
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTapGestures { offset ->
                            val normX = (offset.x / size.width).coerceIn(0.1f, 0.9f)
                            val normY = (offset.y / size.height).coerceIn(0.1f, 0.9f)
                            pinNormX = normX
                            pinNormY = normY

                            val deltaLat = (0.5f - normY) * 0.015
                            val deltaLng = (normX - 0.5f) * 0.015
                            currentLat = 18.5204 + deltaLat
                            currentLng = 73.8567 + deltaLng
                            selectedLandmarkName = null

                            reverseGeocodeAndNotify(currentLat, currentLng)
                        }
                    }
            ) {
                val canvasWidth = size.width
                val canvasHeight = size.height

                drawRect(color = Color(0xFFF1EFE8))

                val blockColor = Color(0xFFE5E3DF)
                for (i in 0..5) {
                    for (j in 0..4) {
                        drawRect(
                            color = blockColor,
                            topLeft = Offset(i * (canvasWidth / 6) + 12f, j * (canvasHeight / 5) + 12f),
                            size = Size((canvasWidth / 6) - 24f, (canvasHeight / 5) - 24f)
                        )
                    }
                }

                drawRect(
                    color = Color(0xFFD4E7D0),
                    topLeft = Offset(canvasWidth * 0.65f, canvasHeight * 0.08f),
                    size = Size(canvasWidth * 0.30f, canvasHeight * 0.35f)
                )

                val waterPath = Path().apply {
                    moveTo(0f, canvasHeight * 0.85f)
                    cubicTo(
                        canvasWidth * 0.3f, canvasHeight * 0.82f,
                        canvasWidth * 0.7f, canvasHeight * 0.95f,
                        canvasWidth, canvasHeight * 0.88f
                    )
                    lineTo(canvasWidth, canvasHeight)
                    lineTo(0f, canvasHeight)
                    close()
                }
                drawPath(waterPath, color = Color(0xFFBCE0FD))

                val streetColor = Color(0xFFFFFFFF)
                for (i in 1..5) {
                    val x = i * (canvasWidth / 6)
                    drawLine(color = streetColor, start = Offset(x, 0f), end = Offset(x, canvasHeight), strokeWidth = 14f)
                }
                for (j in 1..4) {
                    val y = j * (canvasHeight / 5)
                    drawLine(color = streetColor, start = Offset(0f, y), end = Offset(canvasWidth, y), strokeWidth = 14f)
                }

                drawLine(
                    color = Color(0xFFECC040),
                    start = Offset(0f, canvasHeight * 0.48f),
                    end = Offset(canvasWidth, canvasHeight * 0.48f),
                    strokeWidth = 26f
                )
                drawLine(
                    color = Color(0xFFFFD54F),
                    start = Offset(0f, canvasHeight * 0.48f),
                    end = Offset(canvasWidth, canvasHeight * 0.48f),
                    strokeWidth = 22f
                )

                drawLine(
                    color = Color(0xFF0288D1),
                    start = Offset(canvasWidth * 0.35f, 0f),
                    end = Offset(canvasWidth * 0.35f, canvasHeight),
                    strokeWidth = 6f
                )

                drawCircle(color = Color.White, radius = 32f, center = Offset(canvasWidth * 0.35f, canvasHeight * 0.48f))
                drawCircle(color = Color(0xFFD4E7D0), radius = 16f, center = Offset(canvasWidth * 0.35f, canvasHeight * 0.48f))

                val pinPxX = pinNormX * canvasWidth
                val pinPxY = pinNormY * canvasHeight

                drawCircle(color = PrimaryBlue.copy(alpha = 0.22f), radius = 28f * pulseAnim.value, center = Offset(pinPxX, pinPxY))
                drawCircle(color = PrimaryBlue.copy(alpha = 0.15f), radius = 42f * pulseAnim.value, center = Offset(pinPxX, pinPxY))
            }

            Surface(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp),
                shape = RoundedCornerShape(6.dp),
                color = Color.White.copy(alpha = 0.92f),
                shadowElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(imageVector = Icons.Default.Map, contentDescription = null, tint = PrimaryBlue, modifier = Modifier.size(12.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Tap on map to place pin", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                }
            }

            Surface(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .clickable { openInGoogleMaps() },
                shape = RoundedCornerShape(8.dp),
                color = Color.White,
                shadowElevation = 3.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(imageVector = Icons.Default.Explore, contentDescription = "Open in Google Maps", tint = PrimaryBlue, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Google Maps", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = PrimaryBlue)
                }
            }

            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset(
                        x = ((pinNormX - 0.5f) * 260).dp,
                        y = ((pinNormY - 0.5f) * 160).dp
                    )
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.offset(y = (-20).dp)
                ) {
                    Surface(shape = RoundedCornerShape(8.dp), color = DeepBlue, shadowElevation = 4.dp) {
                        Text(
                            text = "Issue Spot",
                            color = Color.White,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = "Selected Location Pin",
                        tint = DangerRed,
                        modifier = Modifier.size(38.dp)
                    )
                }
            }

            Surface(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(10.dp)
                    .size(42.dp)
                    .clickable {
                        locationPermissionLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            )
                        )
                    },
                shape = CircleShape,
                color = Color.White,
                shadowElevation = 4.dp
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (isLocating) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = PrimaryBlue)
                    } else {
                        Icon(
                            imageVector = Icons.Default.MyLocation,
                            contentDescription = "Fetch Current GPS Location",
                            tint = PrimaryBlue,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Surface(
            shape = RoundedCornerShape(12.dp),
            color = SlateTint,
            border = BorderStroke(1.dp, BorderLight),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Default.CheckCircle, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Accurate Coordinates Selected", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                    }

                    Text(
                        text = "%.4f° N, %.4f° E".format(currentLat, currentLng),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = PrimaryBlue
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = if (locality.isNotBlank()) locality else "Central Municipal Zone",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = TextPrimary
                )

                if (ward.isNotBlank()) {
                    Text(
                        text = "Assigned: $ward",
                        fontSize = 11.sp,
                        color = TextSecondary,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
        }
    }
}

/**
 * Interactive City-Wide Civic Issue Map plotting real submitted complaints & issue clusters
 * that have GPS coordinates or municipal area markers.
 */
@Composable
fun CivicIssueMapView(
    complaints: List<Complaint>,
    clusters: List<IssueCluster>,
    selectedCategoryFilter: ComplaintCategory?,
    onSelectComplaint: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val visibleComplaints = remember(complaints, selectedCategoryFilter) {
        complaints.filter {
            (selectedCategoryFilter == null || it.category == selectedCategoryFilter) &&
                it.latitude != null && it.longitude != null
        }
    }

    val centerLat = remember(visibleComplaints) {
        if (visibleComplaints.isEmpty()) 18.5204
        else visibleComplaints.mapNotNull { it.latitude }.average()
    }
    val centerLng = remember(visibleComplaints) {
        if (visibleComplaints.isEmpty()) 73.8567
        else visibleComplaints.mapNotNull { it.longitude }.average()
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(250.dp)
                .clip(RoundedCornerShape(16.dp))
                .border(1.dp, BorderLight, RoundedCornerShape(16.dp))
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                drawRect(color = Color(0xFFF1EFE8))

                for (i in 1..5) {
                    val x = i * (w / 6)
                    drawLine(Color.White, Offset(x, 0f), Offset(x, h), strokeWidth = 10f)
                }
                for (j in 1..4) {
                    val y = j * (h / 5)
                    drawLine(Color.White, Offset(0f, y), Offset(w, y), strokeWidth = 10f)
                }

                // Plot cluster zones first
                clusters.forEach { cl ->
                    val lat = cl.centroidLat ?: return@forEach
                    val lng = cl.centroidLng ?: return@forEach
                    val nx = (0.5f + ((lng - centerLng) / 0.04).toFloat()).coerceIn(0.12f, 0.88f)
                    val ny = (0.5f - ((lat - centerLat) / 0.04).toFloat()).coerceIn(0.15f, 0.85f)
                    drawCircle(
                        color = WarningAmber.copy(alpha = 0.24f),
                        radius = (18f + cl.reportCount * 4f).coerceAtMost(42f),
                        center = Offset(nx * w, ny * h)
                    )
                }

                // Plot complaint markers
                visibleComplaints.forEach { comp ->
                    val lat = comp.latitude ?: return@forEach
                    val lng = comp.longitude ?: return@forEach
                    val nx = (0.5f + ((lng - centerLng) / 0.04).toFloat()).coerceIn(0.10f, 0.90f)
                    val ny = (0.5f - ((lat - centerLat) / 0.04).toFloat()).coerceIn(0.12f, 0.88f)
                    val pinColor = when (comp.effectivePriority) {
                        PriorityLevel.CRITICAL, PriorityLevel.HIGH -> DangerRed
                        PriorityLevel.MEDIUM -> WarningAmber
                        PriorityLevel.LOW -> PrimaryBlue
                    }
                    drawCircle(color = Color.White, radius = 10f, center = Offset(nx * w, ny * h))
                    drawCircle(color = pinColor, radius = 7f, center = Offset(nx * w, ny * h))
                }
            }

            Surface(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp),
                shape = RoundedCornerShape(8.dp),
                color = Color.White.copy(alpha = 0.92f)
            ) {
                Text(
                    text = "${visibleComplaints.size} pinned reports • ${clusters.size} clusters",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = DeepBlue,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }

            if (visibleComplaints.isEmpty()) {
                Surface(
                    modifier = Modifier.align(Alignment.Center),
                    shape = RoundedCornerShape(10.dp),
                    color = Color.White.copy(alpha = 0.94f)
                ) {
                    Text(
                        text = "No geo-pinned reports matching filter.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
        }

        if (visibleComplaints.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                visibleComplaints.take(8).forEach { comp ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = CardBg,
                        border = BorderStroke(1.dp, BorderLight),
                        modifier = Modifier.clickable { onSelectComplaint(comp.id) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = categoryIcon(comp.category),
                                contentDescription = null,
                                tint = PrimaryBlue,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "${comp.id} • ${comp.locality.take(18)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}
