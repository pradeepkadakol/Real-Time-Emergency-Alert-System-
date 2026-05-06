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
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.alert.ui.theme.AlertTheme
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource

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
                    mutableStateOf(if (sharedPrefs.getBoolean("is_registered", false)) "dashboard" else "registration") 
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
fun RegistrationScreen(modifier: Modifier = Modifier, onRegistrationComplete: () -> Unit) {
    val context = LocalContext.current
    val sharedPrefs = context.getSharedPreferences("AlertPrefs", Context.MODE_PRIVATE)
    
    var userName by remember { mutableStateOf("") }
    var userPhone by remember { mutableStateOf("") }
    var contacts by remember { mutableStateOf(mutableListOf<Contact>()) }
    var newContactName by remember { mutableStateOf("") }
    var newContactPhone by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("User Registration", fontSize = 24.sp, fontWeight = FontWeight.Bold)
        
        OutlinedTextField(
            value = userName,
            onValueChange = { userName = it },
            label = { Text("Your Name") },
            modifier = Modifier.fillMaxWidth()
        )
        
        OutlinedTextField(
            value = userPhone,
            onValueChange = { userPhone = it },
            label = { Text("Your Phone Number") },
            modifier = Modifier.fillMaxWidth()
        )

        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
        
        Text("Emergency Contacts", fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
        
        contacts.forEachIndexed { index, contact ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("${contact.name} (${contact.phone})")
                IconButton(onClick = { 
                    val newList = contacts.toMutableList()
                    newList.removeAt(index)
                    contacts = newList
                }) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                OutlinedTextField(
                    value = newContactName,
                    onValueChange = { newContactName = it },
                    label = { Text("Contact Name") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = newContactPhone,
                    onValueChange = { newContactPhone = it },
                    label = { Text("Phone") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            IconButton(onClick = {
                if (newContactName.isNotBlank() && newContactPhone.isNotBlank()) {
                    val newList = contacts.toMutableList()
                    newList.add(Contact(newContactName, newContactPhone))
                    contacts = newList
                    newContactName = ""
                    newContactPhone = ""
                }
            }) {
                Icon(Icons.Default.Add, contentDescription = "Add Contact")
            }
        }

        Button(
            onClick = {
                if (userName.isBlank() || userPhone.isBlank() || contacts.isEmpty()) {
                    Toast.makeText(context, "Please fill all fields and add at least one contact", Toast.LENGTH_SHORT).show()
                } else {
                    saveRegistration(sharedPrefs, userName, userPhone, contacts)
                    onRegistrationComplete()
                }
            },
            modifier = Modifier.fillMaxWidth().padding(top = 16.dp)
        ) {
            Text("Register")
        }
    }
}

private fun saveRegistration(prefs: SharedPreferences, name: String, phone: String, contacts: List<Contact>) {
    val contactStrings = contacts.map { "${it.name}|${it.phone}" }.toSet()
    prefs.edit()
        .putString("user_name", name)
        .putString("user_phone", phone)
        .putStringSet("emergency_contacts", contactStrings)
        .putBoolean("is_registered", true)
        .apply()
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
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        )
    }
    var hasSmsPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.SEND_SMS) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        hasLocationPermission = permissions[Manifest.permission.ACCESS_FINE_LOCATION] ?: hasLocationPermission
        hasSmsPermission = permissions[Manifest.permission.SEND_SMS] ?: hasSmsPermission
    }

    LaunchedEffect(Unit) {
        permissionLauncher.launch(
            arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION,
                Manifest.permission.SEND_SMS,
                Manifest.permission.CALL_PHONE
            )
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(8.dp)
    ) {
        // Top Bar with Profile Icon
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onProfileClick) {
                Icon(
                    imageVector = Icons.Default.AccountCircle,
                    contentDescription = "Profile",
                    modifier = Modifier.size(32.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }

        // Top 60% - Nearby Services
        Column(
            modifier = Modifier
                .weight(0.6f)
                .fillMaxWidth()
                .padding(bottom = 8.dp)
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                .padding(8.dp)
        ) {
            Text(
                text = if (currentEmergencyType.isEmpty()) "Nearby Services will appear here" else "Nearby $currentEmergencyType",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            
            if (nearbyPlaces.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Select an emergency type below to find nearby help.", color = Color.Gray)
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(nearbyPlaces) { place ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(place.name, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                    Text(place.type, fontSize = 12.sp, color = Color.Gray)
                                }
                                Button(
                                    onClick = {
                                        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${place.phone}"))
                                        context.startActivity(intent)
                                    },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                                ) {
                                    Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Call")
                                }
                            }
                        }
                    }
                }
            }
        }

        // Bottom 40% - Welcome and Emergency Buttons
        Column(
            modifier = Modifier
                .weight(0.4f)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(text = "Welcome, $userName", fontSize = 16.sp, color = MaterialTheme.colorScheme.secondary)
            
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                EmergencyButton("Medical", "Medical Emergency!", contacts, fusedLocationClient, context, hasLocationPermission, hasSmsPermission, isSendingAlert, Modifier.weight(1f).height(60.dp)) {
                    isSendingAlert = true
                    currentEmergencyType = "Hospitals"
                    nearbyPlaces = getMockNearbyPlaces("Medical")
                    isSendingAlert = false
                }
                EmergencyButton("Police", "Police Emergency!", contacts, fusedLocationClient, context, hasLocationPermission, hasSmsPermission, isSendingAlert, Modifier.weight(1f).height(60.dp)) {
                    isSendingAlert = true
                    currentEmergencyType = "Police Stations"
                    nearbyPlaces = getMockNearbyPlaces("Police")
                    isSendingAlert = false
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                EmergencyButton("Fire", "Fire Emergency!", contacts, fusedLocationClient, context, hasLocationPermission, hasSmsPermission, isSendingAlert, Modifier.weight(1f).height(60.dp)) {
                    isSendingAlert = true
                    currentEmergencyType = "Fire Stations"
                    nearbyPlaces = getMockNearbyPlaces("Fire")
                    isSendingAlert = false
                }
                EmergencyButton("Combined", "Combined Emergency!", contacts, fusedLocationClient, context, hasLocationPermission, hasSmsPermission, isSendingAlert, Modifier.weight(1f).height(60.dp)) {
                    isSendingAlert = true
                    currentEmergencyType = "Emergency Services"
                    nearbyPlaces = getMockNearbyPlaces("Combined")
                    isSendingAlert = false
                }
            }
        }
    }
}

@Composable
fun ProfileScreen(modifier: Modifier = Modifier, onBack: () -> Unit) {
    val context = LocalContext.current
    val sharedPrefs = context.getSharedPreferences("AlertPrefs", Context.MODE_PRIVATE)
    
    val userName = sharedPrefs.getString("user_name", "") ?: ""
    val userPhone = sharedPrefs.getString("user_phone", "") ?: ""
    
    var contacts by remember { 
        val contactStrings = sharedPrefs.getStringSet("emergency_contacts", emptySet()) ?: emptySet()
        mutableStateOf(contactStrings.map { 
            val parts = it.split("|")
            Contact(parts[0], parts[1])
        }.toMutableList())
    }
    
    var newContactName by remember { mutableStateOf("") }
    var newContactPhone by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Text("User Profile", fontSize = 24.sp, fontWeight = FontWeight.Bold)
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("My Info", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Spacer(Modifier.height(8.dp))
                Text("Name: $userName")
                Text("Phone: $userPhone")
            }
        }

        HorizontalDivider()

        Text("Emergency Contacts", fontSize = 20.sp, fontWeight = FontWeight.SemiBold)

        contacts.forEachIndexed { index, contact ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("${contact.name} (${contact.phone})")
                IconButton(onClick = { 
                    val newList = contacts.toMutableList()
                    newList.removeAt(index)
                    contacts = newList
                    saveRegistration(sharedPrefs, userName, userPhone, contacts)
                }) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Add New Contact", fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = newContactName,
                    onValueChange = { newContactName = it },
                    label = { Text("Contact Name") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = newContactPhone,
                    onValueChange = { newContactPhone = it },
                    label = { Text("Phone") },
                    modifier = Modifier.fillMaxWidth()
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
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("Add")
                }
            }
        }
    }
}

@Composable
fun EmergencyButton(
    label: String,
    message: String,
    contacts: List<Contact>,
    fusedLocationClient: FusedLocationProviderClient,
    context: Context,
    hasLocationPermission: Boolean,
    hasSmsPermission: Boolean,
    isSending: Boolean,
    modifier: Modifier = Modifier,
    onAction: () -> Unit
) {
    Button(
        onClick = {
            if (isSending) return@Button
            if (contacts.isEmpty()) {
                Toast.makeText(context, "No emergency contacts found. Please register.", Toast.LENGTH_SHORT).show()
                return@Button
            }
            if (hasLocationPermission && hasSmsPermission) {
                sendEmergencyAlertToAll(context, contacts, message, fusedLocationClient)
                onAction()
            } else {
                Toast.makeText(context, "Permissions not granted", Toast.LENGTH_SHORT).show()
            }
        },
        modifier = modifier,
        enabled = !isSending,
        colors = ButtonDefaults.buttonColors(
            containerColor = if (label == "Combined") MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
        ),
        shape = RoundedCornerShape(8.dp)
    ) {
        Text(label, fontSize = 16.sp, fontWeight = FontWeight.Bold)
    }
}

private fun sendEmergencyAlertToAll(
    context: Context,
    contacts: List<Contact>,
    emergencyType: String,
    fusedLocationClient: FusedLocationProviderClient
) {
    if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
        return
    }

    // Get location and send SMS once
    fusedLocationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, CancellationTokenSource().token)
        .addOnSuccessListener { location: Location? ->
            val lat = location?.latitude
            val lon = location?.longitude
            
            // Simplified URL to ensure it shows up clearly in SMS
            val locationUrl = if (lat != null && lon != null) {
                "https://www.google.com/maps?q=$lat,$lon"
            } else {
                "Location not available"
            }
            
            val userName = context.getSharedPreferences("AlertPrefs", Context.MODE_PRIVATE).getString("user_name", "Someone")
            val fullMessage = "EMERGENCY! $userName needs help. Type: $emergencyType. Location: $locationUrl"
            
            try {
                val smsManager = context.getSystemService(SmsManager::class.java)
                val parts = smsManager.divideMessage(fullMessage)
                
                // Use a Set of phone numbers to avoid duplicates
                val uniqueNumbers = contacts.map { it.phone }.toSet()
                
                uniqueNumbers.forEach { phone ->
                    smsManager.sendMultipartTextMessage(phone, null, parts, null, null)
                }
                
                Toast.makeText(context, "Alert sent to ${uniqueNumbers.size} contacts", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(context, "Failed to send SMS: ${e.message}", Toast.LENGTH_LONG).show()
                e.printStackTrace()
            }
        }
        .addOnFailureListener {
            Toast.makeText(context, "Critical: Location failed. Sending alert without coordinates.", Toast.LENGTH_SHORT).show()
            // Fallback: send without location if GPS fails
            val userName = context.getSharedPreferences("AlertPrefs", Context.MODE_PRIVATE).getString("user_name", "Someone")
            val fallbackMessage = "EMERGENCY! $userName needs help. Type: $emergencyType. (Location unavailable)"
            val smsManager = context.getSystemService(SmsManager::class.java)
            val parts = smsManager.divideMessage(fallbackMessage)
            contacts.map { it.phone }.toSet().forEach { phone ->
                smsManager.sendMultipartTextMessage(phone, null, parts, null, null)
            }
        }
}

fun getMockNearbyPlaces(category: String): List<NearbyPlace> {
    return when (category) {
        "Medical" -> listOf(
            NearbyPlace("City General Hospital", "911", "Hospital"),
            NearbyPlace("St. Mary's Medical Center", "911", "Hospital"),
            NearbyPlace("Emergency Care Clinic", "911", "Clinic"),
            NearbyPlace("HealthFirst Hospital", "911", "Hospital"),
            NearbyPlace("Metro Life Care", "911", "Hospital")
        )
        "Police" -> listOf(
            NearbyPlace("Central Police Station", "100", "Police"),
            NearbyPlace("District Precinct 4", "100", "Police"),
            NearbyPlace("North Side Police Dept", "100", "Police"),
            NearbyPlace("East Precinct Station", "100", "Police"),
            NearbyPlace("Police Highway Patrol", "100", "Police")
        )
        "Fire" -> listOf(
            NearbyPlace("Fire Station 1", "101", "Fire"),
            NearbyPlace("Fire Station 7", "101", "Fire"),
            NearbyPlace("Volunteer Fire Dept", "101", "Fire"),
            NearbyPlace("Metro Fire Station", "101", "Fire"),
            NearbyPlace("Fire Rescue HQ", "101", "Fire")
        )
        "Combined" -> listOf(
            NearbyPlace("City General Hospital", "911", "Hospital"),
            NearbyPlace("St. Mary's Medical Center", "911", "Hospital"),
            NearbyPlace("Emergency Care Clinic", "911", "Hospital"),
            NearbyPlace("Central Police Station", "100", "Police"),
            NearbyPlace("District Precinct 4", "100", "Police"),
            NearbyPlace("North Side Police Dept", "100", "Police"),
            NearbyPlace("Fire Station 1", "101", "Fire"),
            NearbyPlace("Fire Station 7", "101", "Fire"),
            NearbyPlace("Metro Fire Station", "101", "Fire")
        )
        else -> emptyList()
    }
}
