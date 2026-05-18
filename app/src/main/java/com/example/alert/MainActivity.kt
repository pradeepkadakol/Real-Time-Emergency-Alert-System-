package com.example.alert

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.location.Location
import android.net.Uri
import android.os.Bundle
import android.telephony.SmsManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.alert.ui.theme.AlertTheme
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.PI

data class Contact(val name: String, val phone: String)
data class NearbyPlace(val name: String, val phone: String, val type: String)

class MainActivity : ComponentActivity() {
    private lateinit var fusedLocationClient: FusedLocationProviderClient

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)
        enableEdgeToEdge()
        
        val sharedPrefs = getSharedPreferences("AlertPrefs", MODE_PRIVATE)
        
        setContent {
            AlertTheme {
                var currentScreen by remember { 
                    mutableStateOf("registration")
                }
                
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    when (currentScreen) {
                        "registration" -> {
                            RegistrationScreen(
                                modifier = Modifier.padding(innerPadding),
                                onRegistrationComplete = { currentScreen = "dashboard" }
                            )
                        }
                        "dashboard" -> {
                            EmergencyDashboard(
                                modifier = Modifier.padding(innerPadding),
                                fusedLocationClient = fusedLocationClient,
                                onProfileClick = { currentScreen = "profile" }
                            )
                        }
                        "profile" -> {
                            ProfileScreen(
                                modifier = Modifier.padding(innerPadding),
                                onBack = { currentScreen = "dashboard" }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HexagonPattern(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val hexSize = 80f
        val w = Math.sqrt(3.0).toFloat() * hexSize
        val h = hexSize * 1.5f
        val color = Color(0xFFE0E0E0).copy(alpha = 0.4f)
        
        for (y in -1..(size.height / h).toInt() + 1) {
            val xOffset = if (y % 2 == 0) 0f else w / 2f
            for (x in -1..(size.width / w).toInt() + 1) {
                val cx = x * w + xOffset
                val cy = y * h
                
                val points = (0..5).map { i ->
                    val angle = (60 * i - 30) * PI / 180
                    Offset(
                        (cx + hexSize * cos(angle)).toFloat(),
                        (cy + hexSize * sin(angle)).toFloat()
                    )
                }
                
                for (i in 0..5) {
                    drawLine(
                        color = color,
                        start = points[i],
                        end = points[(i + 1) % 6],
                        strokeWidth = 1f
                    )
                }
            }
        }
    }
}

@Composable
fun PolicemanIcon(modifier: Modifier = Modifier, shimmerAlpha: Float = 0f) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        
        // Cap Dome
        val capPath = Path().apply {
            moveTo(w * 0.3f, h * 0.15f)
            quadraticTo(w * 0.5f, h * 0.05f, w * 0.7f, h * 0.15f)
            lineTo(w * 0.75f, h * 0.25f)
            lineTo(w * 0.25f, h * 0.25f)
            close()
        }
        drawPath(capPath, Color(0xFF5A4A1A))
        
        // Cap Band
        drawRect(Color(0xFF2A1F00), Offset(w * 0.25f, h * 0.23f), size = androidx.compose.ui.geometry.Size(w * 0.5f, h * 0.05f))
        drawLine(Color(0xFFE9C46A), Offset(w * 0.25f, h * 0.255f), Offset(w * 0.75f, h * 0.255f), strokeWidth = 1f)
        
        // Badge
        drawCircle(Color.White, radius = w * 0.035f, center = Offset(w * 0.5f, h * 0.205f))
        drawCircle(Color(0xFFE9C46A), radius = w * 0.035f, center = Offset(w * 0.5f, h * 0.205f), style = Stroke(1f))
        
        // Peaked Brim
        val brimPath = Path().apply {
            moveTo(w * 0.25f, h * 0.28f)
            quadraticTo(w * 0.5f, h * 0.33f, w * 0.75f, h * 0.28f)
            lineTo(w * 0.7f, h * 0.25f)
            lineTo(w * 0.3f, h * 0.25f)
            close()
        }
        drawPath(brimPath, Color(0xFF1A1A1A))

        // Ears
        drawOval(Color(0xFFC9956A), Offset(w * 0.28f, h * 0.4f), size = androidx.compose.ui.geometry.Size(w * 0.08f, h * 0.12f))
        drawOval(Color(0xFFC9956A), Offset(w * 0.64f, h * 0.4f), size = androidx.compose.ui.geometry.Size(w * 0.08f, h * 0.12f))

        // Face
        val facePath = Path().apply {
            moveTo(w * 0.35f, h * 0.28f)
            lineTo(w * 0.65f, h * 0.28f)
            lineTo(w * 0.65f, h * 0.5f)
            quadraticTo(w * 0.5f, h * 0.62f, w * 0.35f, h * 0.5f)
            close()
        }
        drawPath(facePath, Color(0xFFC9956A))
        
        // Neck
        drawRect(Color(0xFFC9956A), Offset(w * 0.46f, h * 0.58f), size = androidx.compose.ui.geometry.Size(w * 0.08f, h * 0.05f))
        
        // Uniform Body
        val bodyPath = Path().apply {
            moveTo(w * 0.2f, h * 0.63f)
            lineTo(w * 0.8f, h * 0.63f)
            lineTo(w * 0.85f, h * 0.95f)
            lineTo(w * 0.15f, h * 0.95f)
            close()
        }
        drawPath(bodyPath, Color(0xFF7A6B30))
        
        // Side shading
        drawPath(Path().apply {
            moveTo(w * 0.2f, h * 0.63f)
            lineTo(w * 0.3f, h * 0.63f)
            lineTo(w * 0.25f, h * 0.95f)
            lineTo(w * 0.15f, h * 0.95f)
            close()
        }, Color(0xFF6A5C28))
        drawPath(Path().apply {
            moveTo(w * 0.8f, h * 0.63f)
            lineTo(w * 0.7f, h * 0.63f)
            lineTo(w * 0.75f, h * 0.95f)
            lineTo(w * 0.85f, h * 0.95f)
            close()
        }, Color(0xFF6A5C28))
        
        // V-neck shirt
        drawPath(Path().apply {
            moveTo(w * 0.42f, h * 0.63f)
            lineTo(w * 0.58f, h * 0.63f)
            lineTo(w * 0.5f, h * 0.72f)
            close()
        }, Color(0xFF1A1A1A))
        
        // Pockets
        drawRect(Color(0xFF6A5C28), Offset(w * 0.32f, h * 0.75f), size = androidx.compose.ui.geometry.Size(w * 0.14f, h * 0.1f))
        drawRect(Color(0xFF2A1F00), Offset(w * 0.32f, h * 0.75f), size = androidx.compose.ui.geometry.Size(w * 0.14f, h * 0.025f))
        
        drawRect(Color(0xFF6A5C28), Offset(w * 0.54f, h * 0.75f), size = androidx.compose.ui.geometry.Size(w * 0.14f, h * 0.1f))
        drawRect(Color(0xFF2A1F00), Offset(w * 0.54f, h * 0.75f), size = androidx.compose.ui.geometry.Size(w * 0.14f, h * 0.025f))
        
        // Medal Ribbons
        drawRect(Color(0xFFE63946), Offset(w * 0.32f, h * 0.72f), size = androidx.compose.ui.geometry.Size(w * 0.04f, h * 0.02f))
        drawRect(Color(0xFF2A9D8F), Offset(w * 0.36f, h * 0.72f), size = androidx.compose.ui.geometry.Size(w * 0.04f, h * 0.02f))
        drawRect(Color(0xFFE9C46A), Offset(w * 0.4f, h * 0.72f), size = androidx.compose.ui.geometry.Size(w * 0.04f, h * 0.02f))
        
        // Shoulder patches
        drawRect(Color(0xFF4A3F1A), Offset(w * 0.15f, h * 0.62f), size = androidx.compose.ui.geometry.Size(w * 0.18f, h * 0.05f))
        drawRect(Color(0xFF4A3F1A), Offset(w * 0.67f, h * 0.62f), size = androidx.compose.ui.geometry.Size(w * 0.18f, h * 0.05f))
        
        // Shoulder Stars
        fun drawStar(cx: Float, cy: Float) {
            val starPath = Path().apply {
                val r = w * 0.025f
                for (i in 0..4) {
                    val angle = (i * 72 - 90) * PI / 180
                    val px = cx + r * cos(angle)
                    val py = cy + r * sin(angle)
                    if (i == 0) moveTo(px.toFloat(), py.toFloat()) else lineTo(px.toFloat(), py.toFloat())
                    val angleInner = (i * 72 - 90 + 36) * PI / 180
                    lineTo((cx + r * 0.4 * cos(angleInner)).toFloat(), (cy + r * 0.4 * sin(angleInner)).toFloat())
                }
                close()
            }
            drawPath(starPath, Color(0xFFE9C46A))
        }
        drawStar(w * 0.24f, h * 0.645f)
        drawStar(w * 0.76f, h * 0.645f)
        
        // Arms
        drawRect(Color(0xFF7A6B30), Offset(w * 0.1f, h * 0.65f), size = androidx.compose.ui.geometry.Size(w * 0.1f, h * 0.2f))
        drawRect(Color(0xFF7A6B30), Offset(w * 0.8f, h * 0.65f), size = androidx.compose.ui.geometry.Size(w * 0.1f, h * 0.2f))
        
        // Hands
        drawOval(Color(0xFFC9956A), Offset(w * 0.1f, h * 0.85f), size = androidx.compose.ui.geometry.Size(w * 0.1f, h * 0.08f))
        drawOval(Color(0xFFC9956A), Offset(w * 0.8f, h * 0.85f), size = androidx.compose.ui.geometry.Size(w * 0.1f, h * 0.08f))

        // Belt & Buckle
        drawRect(Color(0xFF2A1F00), Offset(w * 0.15f, h * 0.95f), size = androidx.compose.ui.geometry.Size(w * 0.7f, h * 0.05f))
        drawRect(Color(0xFFE9C46A), Offset(w * 0.44f, h * 0.94f), size = androidx.compose.ui.geometry.Size(w * 0.12f, h * 0.07f))

        if (shimmerAlpha > 0f) {
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(Color.Transparent, Color.White.copy(alpha = shimmerAlpha), Color.Transparent),
                    start = Offset(0f, 0f), end = Offset(w, h)
                ),
                size = size
            )
        }
    }
}

@Composable
fun EmergencyDashboard(
    modifier: Modifier = Modifier, 
    fusedLocationClient: FusedLocationProviderClient,
    onProfileClick: () -> Unit
) {
    val context = LocalContext.current
    val sharedPrefs = context.getSharedPreferences("AlertPrefs", Context.MODE_PRIVATE)
    val userName = sharedPrefs.getString("user_name", "User") ?: "User"
    val contactStrings = sharedPrefs.getStringSet("emergency_contacts", emptySet()) ?: emptySet()
    val contacts = contactStrings.map { 
        val parts = it.split("|")
        Contact(parts[0], parts[1])
    }

    var nearbyPlaces by remember { mutableStateOf<List<NearbyPlace>>(emptyList()) }
    var currentEmergencyType by remember { mutableStateOf("") }
    var isSendingAlert by remember { mutableStateOf(false) }

    var hasLocationPermission by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED)
    }
    var hasSmsPermission by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.SEND_SMS) == PackageManager.PERMISSION_GRANTED)
    }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { permissions ->
        hasLocationPermission = permissions[Manifest.permission.ACCESS_FINE_LOCATION] ?: hasLocationPermission
        hasSmsPermission = permissions[Manifest.permission.SEND_SMS] ?: hasSmsPermission
    }

    LaunchedEffect(Unit) {
        permissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.SEND_SMS, Manifest.permission.CALL_PHONE))
    }

    Box(modifier = modifier.fillMaxSize().background(Color.White)) {
        HexagonPattern()

        Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            // Profile Icon
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.TopEnd) {
                IconButton(onClick = onProfileClick) {
                    Box(modifier = Modifier.size(48.dp).shadow(6.dp, RoundedCornerShape(50)).background(Brush.linearGradient(listOf(Color(0xFF42A5F5), Color(0xFF1565C0))), RoundedCornerShape(50)), contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Person, contentDescription = "Profile", tint = Color.White)
                    }
                }
            }

            // Welcome Text
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp, bottom = 30.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Welcome,",
                    fontSize = 32.sp,
                    fontFamily = FontFamily.Serif,
                    color = Color(0xFF1A1A2E),
                    textAlign = TextAlign.Center
                )
                Text(
                    text = userName,
                    fontSize = 42.sp,
                    fontFamily = FontFamily.Serif,
                    color = Color(0xFF1565C0),
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    lineHeight = 46.sp
                )
            }

            // Content Area
            Box(modifier = Modifier.weight(1f)) {
                if (currentEmergencyType.isEmpty()) {
                    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                            StaggeredEmergencyButton(0, "Medical", contacts, fusedLocationClient, context, hasLocationPermission, hasSmsPermission, isSendingAlert, Modifier.weight(1f).aspectRatio(0.82f)) {
                                currentEmergencyType = "Hospitals"; nearbyPlaces = getMockNearbyPlaces("Medical")
                            }
                            StaggeredEmergencyButton(1, "Police", contacts, fusedLocationClient, context, hasLocationPermission, hasSmsPermission, isSendingAlert, Modifier.weight(1f).aspectRatio(0.82f)) {
                                currentEmergencyType = "Police Stations"; nearbyPlaces = getMockNearbyPlaces("Police")
                            }
                        }
                        Spacer(modifier = Modifier.height(20.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                            StaggeredEmergencyButton(2, "Fire", contacts, fusedLocationClient, context, hasLocationPermission, hasSmsPermission, isSendingAlert, Modifier.weight(1f).aspectRatio(0.82f)) {
                                currentEmergencyType = "Fire Stations"; nearbyPlaces = getMockNearbyPlaces("Fire")
                            }
                            StaggeredEmergencyButton(3, "Big Emergency", contacts, fusedLocationClient, context, hasLocationPermission, hasSmsPermission, isSendingAlert, Modifier.weight(1f).aspectRatio(0.82f)) {
                                currentEmergencyType = "Emergency Services"; nearbyPlaces = getMockNearbyPlaces("Big Emergency")
                            }
                        }
                    }
                } else {
                    NearbyServicesView(currentEmergencyType, nearbyPlaces, context) { currentEmergencyType = "" }
                }
            }
        }
    }
}

@Composable
fun NearbyServicesView(type: String, places: List<NearbyPlace>, context: Context, onBack: () -> Unit) {
    Card(modifier = Modifier.fillMaxSize(), colors = CardDefaults.cardColors(containerColor = Color(0xFFF8F9FA)), elevation = CardDefaults.cardElevation(10.dp), shape = RoundedCornerShape(24.dp)) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(text = "Nearby $type", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1A1A2E), modifier = Modifier.padding(bottom = 20.dp))
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.weight(1f)) {
                items(places) { place ->
                    Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White), elevation = CardDefaults.cardElevation(2.dp), shape = RoundedCornerShape(12.dp)) {
                        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(place.name, fontWeight = FontWeight.Bold, fontSize = 16.sp); Text(place.type, fontSize = 12.sp, color = Color.Gray)
                            }
                            IconButton(onClick = { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${place.phone}"))) }, modifier = Modifier.background(Color(0xFF1565C0), RoundedCornerShape(50))) {
                                Icon(Icons.Default.Call, contentDescription = null, tint = Color.White)
                            }
                        }
                    }
                }
            }
            Button(onClick = onBack, modifier = Modifier.fillMaxWidth().padding(top = 16.dp), colors = ButtonDefaults.buttonColors(containerColor = Color.Red)) {
                Text("BACK TO DASHBOARD", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun StaggeredEmergencyButton(index: Int, label: String, contacts: List<Contact>, fusedLocationClient: FusedLocationProviderClient, context: Context, hasLocationPermission: Boolean, hasSmsPermission: Boolean, isSending: Boolean, modifier: Modifier = Modifier, onAction: () -> Unit) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { kotlinx.coroutines.delay(index * 100L); visible = true }
    AnimatedVisibility(visible = visible, enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(animationSpec = tween(500)), modifier = modifier) {
        EmergencyButton(label, "Emergency!", contacts, fusedLocationClient, context, hasLocationPermission, hasSmsPermission, isSending, Modifier.fillMaxSize(), onAction)
    }
}

@Composable
fun EmergencyButton(label: String, message: String, contacts: List<Contact>, fusedLocationClient: FusedLocationProviderClient, context: Context, hasLocationPermission: Boolean, hasSmsPermission: Boolean, isSending: Boolean, modifier: Modifier = Modifier, onAction: () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val backgroundColor = when (label) {
        "Medical" -> Color(0xFF00897B); "Police" -> Color(0xFF1A237E); "Fire" -> Color(0xFFE64A19); "Big Emergency" -> Color(0xFFC62828)
        else -> Color.Gray
    }

    Surface(
        onClick = { if (!isSending) { if (contacts.isEmpty()) Toast.makeText(context, "No contacts found", Toast.LENGTH_SHORT).show() else if (hasLocationPermission && hasSmsPermission) { sendEmergencyAlertToAll(context, contacts, message, fusedLocationClient); onAction() } else Toast.makeText(context, "Permissions required", Toast.LENGTH_SHORT).show() } },
        interactionSource = interactionSource,
        modifier = modifier.shadow(if (isPressed) 12.dp else 6.dp, RoundedCornerShape(24.dp)),
        shape = RoundedCornerShape(24.dp), color = backgroundColor
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Glass Shine
            Box(modifier = Modifier.fillMaxWidth().fillMaxHeight(0.5f).background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.25f), Color.Transparent))))

            Column(modifier = Modifier.fillMaxSize().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.weight(1f)) {
                    when (label) {
                        "Medical" -> Box(
                            modifier = Modifier.size(90.dp).drawBehind { 
                                drawCircle(Color.White, radius = size.minDimension * 0.4f)
                            }, 
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(60.dp), tint = Color.Red)
                        }
                        "Police" -> PolicemanIcon(modifier = Modifier.size(110.dp), shimmerAlpha = 0f)
                        "Fire" -> Icon(Icons.Default.Whatshot, contentDescription = null, modifier = Modifier.size(75.dp), tint = Color(0xFFFFE082))
                        "Big Emergency" -> Box(modifier = Modifier.size(70.dp)) { 
                            Icon(Icons.Default.Warning, contentDescription = null, modifier = Modifier.fillMaxSize(), tint = Color.White) 
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(text = label.uppercase(), fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, letterSpacing = 2.sp, textAlign = TextAlign.Center)
            }
        }
    }
}

@Composable
fun RegistrationScreen(modifier: Modifier = Modifier, onRegistrationComplete: () -> Unit) {
    val context = LocalContext.current
    val sharedPrefs = context.getSharedPreferences("AlertPrefs", Context.MODE_PRIVATE)
    
    var userName by remember { mutableStateOf("") }
    var userPhone by remember { mutableStateOf("") }
    var contacts by remember { mutableStateOf(mutableListOf<Contact>()) }
    var newContactName by remember { mutableStateOf("") }
    var newContactPhone by remember { mutableStateOf("") }

    Column(
        modifier = modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("User Registration", fontSize = 24.sp, fontWeight = FontWeight.Bold)
        OutlinedTextField(value = userName, onValueChange = { userName = it }, label = { Text("Your Name") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = userPhone, onValueChange = { userPhone = it }, label = { Text("Your Phone Number") }, modifier = Modifier.fillMaxWidth())
        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
        Text("Emergency Contacts", fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
        contacts.forEachIndexed { index, contact ->
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text("${contact.name} (${contact.phone})")
                IconButton(onClick = { val newList = contacts.toMutableList(); newList.removeAt(index); contacts = newList }) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color.Red)
                }
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(modifier = Modifier.weight(1f)) {
                OutlinedTextField(value = newContactName, onValueChange = { newContactName = it }, label = { Text("Contact Name") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = newContactPhone, onValueChange = { newContactPhone = it }, label = { Text("Phone") }, modifier = Modifier.fillMaxWidth())
            }
            IconButton(onClick = { if (newContactName.isNotBlank() && newContactPhone.isNotBlank()) { val newList = contacts.toMutableList(); newList.add(Contact(newContactName, newContactPhone)); contacts = newList; newContactName = ""; newContactPhone = "" } }) {
                Icon(Icons.Default.Add, contentDescription = "Add Contact")
            }
        }
        Button(onClick = { if (userName.isBlank() || userPhone.isBlank() || contacts.isEmpty()) Toast.makeText(context, "Please fill all fields", Toast.LENGTH_SHORT).show() else { saveRegistration(sharedPrefs, userName, userPhone, contacts); onRegistrationComplete() } }, modifier = Modifier.fillMaxWidth().padding(top = 16.dp)) {
            Text("Register")
        }
    }
}

private fun saveRegistration(prefs: SharedPreferences, name: String, phone: String, contacts: List<Contact>) {
    val contactStrings = contacts.map { "${it.name}|${it.phone}" }.toSet()
    prefs.edit().putString("user_name", name).putString("user_phone", phone).putStringSet("emergency_contacts", contactStrings).putBoolean("is_registered", true).apply()
}

@Composable
fun ProfileScreen(modifier: Modifier = Modifier, onBack: () -> Unit) {
    val context = LocalContext.current
    val sharedPrefs = context.getSharedPreferences("AlertPrefs", Context.MODE_PRIVATE)
    
    var userName by remember { mutableStateOf(sharedPrefs.getString("user_name", "") ?: "") }
    var userPhone by remember { mutableStateOf(sharedPrefs.getString("user_phone", "") ?: "") }
    var isEditing by remember { mutableStateOf(false) }

    var contacts by remember { 
        val contactStrings = sharedPrefs.getStringSet("emergency_contacts", emptySet()) ?: emptySet()
        mutableStateOf(contactStrings.map { val parts = it.split("|"); Contact(parts[0], parts[1]) }.toMutableList())
    }
    
    var newContactName by remember { mutableStateOf("") }
    var newContactPhone by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) { 
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.Black) 
            }
            Text("User Profile", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Color.Black)
        }

        // My Info Card with Edit Option
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFF5F5F5)),
            elevation = CardDefaults.cardElevation(4.dp),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("My Info", fontWeight = FontWeight.Bold, fontSize = 20.sp, color = Color.Black)
                    TextButton(onClick = { 
                        if (isEditing) {
                            saveRegistration(sharedPrefs, userName, userPhone, contacts)
                        }
                        isEditing = !isEditing 
                    }) {
                        Text(if (isEditing) "SAVE" else "EDIT", color = Color(0xFF1565C0), fontWeight = FontWeight.Bold)
                    }
                }
                
                Spacer(Modifier.height(8.dp))

                if (isEditing) {
                    OutlinedTextField(
                        value = userName,
                        onValueChange = { userName = it },
                        label = { Text("Name") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = userPhone,
                        onValueChange = { userPhone = it },
                        label = { Text("Phone") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                } else {
                    Text("Name: $userName", fontSize = 16.sp, color = Color.DarkGray)
                    Text("Phone: $userPhone", fontSize = 16.sp, color = Color.DarkGray)
                }
            }
        }

        HorizontalDivider(color = Color.LightGray.copy(alpha = 0.5f))

        Text("Emergency Contacts", fontSize = 22.sp, fontWeight = FontWeight.SemiBold, color = Color.Black)

        contacts.forEachIndexed { index, contact ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, Color(0xFFEEEEEE)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(contact.name, fontWeight = FontWeight.Bold, color = Color.Black)
                        Text(contact.phone, color = Color.Gray)
                    }
                    IconButton(onClick = { 
                        val newList = contacts.toMutableList()
                        newList.removeAt(index)
                        contacts = newList
                        saveRegistration(sharedPrefs, userName, userPhone, contacts)
                    }) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color.Red)
                    }
                }
            }
        }

        // Add New Contact Section
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFF5F5F5)),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Add New Contact", fontWeight = FontWeight.Bold, color = Color.Black)
                OutlinedTextField(
                    value = newContactName,
                    onValueChange = { newContactName = it },
                    label = { Text("Contact Name") },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Color(0xFF1565C0))
                )
                OutlinedTextField(
                    value = newContactPhone,
                    onValueChange = { newContactPhone = it },
                    label = { Text("Phone") },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Color(0xFF1565C0))
                )
                Button(
                    onClick = { 
                        if (newContactName.isNotBlank() && newContactPhone.isNotBlank()) {
                            val newList = contacts.toMutableList()
                            newList.add(Contact(newContactName, newContactPhone))
                            contacts = newList
                            saveRegistration(sharedPrefs, userName, userPhone, contacts)
                            newContactName = ""
                            newContactPhone = ""
                        }
                    },
                    modifier = Modifier.align(Alignment.End),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFAB91)), // Light coral from image
                    shape = RoundedCornerShape(50)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, tint = Color(0xFF311B92))
                    Spacer(Modifier.width(4.dp))
                    Text("Add", color = Color(0xFF311B92), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

private fun sendEmergencyAlertToAll(context: Context, contacts: List<Contact>, emergencyType: String, fusedLocationClient: FusedLocationProviderClient) {
    if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) return
    fusedLocationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, CancellationTokenSource().token).addOnSuccessListener { location: Location? ->
        val lat = location?.latitude; val lon = location?.longitude
        val locationUrl = if (lat != null && lon != null) "https://www.google.com/maps?q=$lat,$lon" else "Location not available"
        val userName = context.getSharedPreferences("AlertPrefs", Context.MODE_PRIVATE).getString("user_name", "Someone")
        val fullMessage = "EMERGENCY! $userName needs help. Type: $emergencyType. Location: $locationUrl"
        try {
            val smsManager = context.getSystemService(SmsManager::class.java)
            val parts = smsManager.divideMessage(fullMessage)
            val uniqueNumbers = contacts.map { it.phone }.toSet()
            uniqueNumbers.forEach { phone -> smsManager.sendMultipartTextMessage(phone, null, parts, null, null) }
            Toast.makeText(context, "Alert sent to ${uniqueNumbers.size} contacts", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) { Toast.makeText(context, "Failed to send SMS: ${e.message}", Toast.LENGTH_LONG).show() }
    }.addOnFailureListener {
        val userName = context.getSharedPreferences("AlertPrefs", Context.MODE_PRIVATE).getString("user_name", "Someone")
        val fallbackMessage = "EMERGENCY! $userName needs help. Type: $emergencyType. (Location unavailable)"
        val smsManager = context.getSystemService(SmsManager::class.java)
        val parts = smsManager.divideMessage(fallbackMessage)
        contacts.map { it.phone }.toSet().forEach { phone -> smsManager.sendMultipartTextMessage(phone, null, parts, null, null) }
    }
}

fun getMockNearbyPlaces(category: String): List<NearbyPlace> {
    return when (category) {
        "Medical" -> listOf(NearbyPlace("City General Hospital", "911", "Hospital"), NearbyPlace("St. Mary's Medical Center", "911", "Hospital"), NearbyPlace("Emergency Care Clinic", "911", "Clinic"))
        "Police" -> listOf(NearbyPlace("Central Police Station", "100", "Police"), NearbyPlace("District Precinct 4", "100", "Police"), NearbyPlace("North Side Police Dept", "100", "Police"))
        "Fire" -> listOf(NearbyPlace("Fire Station 1", "101", "Fire"), NearbyPlace("Fire Station 7", "101", "Fire"), NearbyPlace("Volunteer Fire Dept", "101", "Fire"))
        "Big Emergency" -> listOf(NearbyPlace("City General Hospital", "911", "Hospital"), NearbyPlace("Central Police Station", "100", "Police"), NearbyPlace("Fire Station 1", "101", "Fire"))
        else -> emptyList()
    }
}
