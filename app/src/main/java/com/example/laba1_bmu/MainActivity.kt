package com.example.laba1_bmu

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.ContactsContract
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavHostController
import androidx.navigation.compose.*
import coil.compose.AsyncImage
import androidx.core.net.toUri
import androidx.compose.material.icons.filled.Public

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            ContactsApp()
        }
    }

    @Composable
    fun ContactsApp()
    {
        val navController = rememberNavController()
        val context = LocalContext.current

        var contacts by remember { mutableStateOf(listOf<String>()) }
        var permissionGranted by remember { mutableStateOf(false) }

        val contactImages = remember { mutableStateMapOf<String, List<String>>() }

        val permissionLauncher =
            rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission()
            ) { isGranted ->
                permissionGranted = isGranted
                if (isGranted) {
                    //Toast.makeText(context, "Доступ к контактам разрешен", Toast.LENGTH_LONG).show()
                } else {
                    Toast.makeText(context, "ДОСТУП К КОНТАКТАМ ЗАПРЕЩЕН", Toast.LENGTH_LONG).show()
                }
            }
        LaunchedEffect(Unit) {
            when {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.READ_CONTACTS
                ) == PackageManager.PERMISSION_GRANTED -> {
                    permissionGranted = true
                }
                else -> {
                    permissionLauncher.launch(Manifest.permission.READ_CONTACTS)
                }
            }
        }

        LaunchedEffect(permissionGranted) {
            if(permissionGranted) {
                contacts = loadContacts(context)
            }
        }

        NavHost(navController = navController, startDestination = "contacts") {
            composable("contacts") {
                if(permissionGranted) {
                    ContactsScreen(contacts) { contact ->
                        navController.navigate("detail/$contact")
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize(),
                        contentAlignment = androidx.compose.ui.Alignment.Center
                    ) {
                        Text("Нет доступа к контактам")
                    }
                }
            }

            composable("detail/{contactName}") { backStackEntry ->
                val contactName = backStackEntry.arguments?.getString("contactName") ?: ""
                ContactDetailScreen(contactName = Uri.decode(contactName), navController = navController, contactImages = contactImages)
            }
        }
    }

    fun loadContacts(context: android.content.Context): List<String> {
        val contactList = mutableListOf<String>()

        val cursor = context.contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            null,
            null,
            null,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " ASC"
        )

        cursor?.use {
            while(it.moveToNext()) {
                val name = it.getString(
                    it.getColumnIndexOrThrow(
                        ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME
                    )
                )

                val phone = it.getString(
                    it.getColumnIndexOrThrow(
                        ContactsContract.CommonDataKinds.Phone.NUMBER
                    )
                )

                contactList.add("$name\n$phone")
            }
        }
        return contactList
    }

    @Composable
    fun ContactsScreen(contacts: List<String>, onContactClick: (String) -> Unit) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 32.dp)
                .padding(horizontal = 16.dp)
        ) {
            items(contacts) { contact ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    onClick = { onContactClick(contact) }
                ) {
                    Text(
                        text = contact,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        }
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    fun ContactDetailScreen(contactName: String,
                            navController: NavHostController,
                            contactImages: SnapshotStateMap<String, List<String>>) {
        val context = LocalContext.current
        var imageUris by remember { mutableStateOf(contactImages[contactName] ?: listOf()) }

        val mediaPermission = Manifest.permission.READ_MEDIA_IMAGES

        val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            uri?.let {
                imageUris = imageUris + it.toString()
                contactImages[contactName] = imageUris
            }
        }

        val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if(granted) {
                imagePicker.launch("image/*")
            } else {
                Toast.makeText(context, "Доступ к изображениям запрещен", Toast.LENGTH_LONG).show()
            }
        }

        var showUrlDialog by remember { mutableStateOf(false) }
        var urlInput by remember { mutableStateOf("") }

        if(showUrlDialog) {
            AlertDialog(
                onDismissRequest = { showUrlDialog = false },
                title = { Text("Добавить изображение из интернета") },
                text = {
                    TextField(
                        value = urlInput,
                        onValueChange = { urlInput = it },
                        label = { Text("Введите URL изображения") },
                        singleLine = true
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            if(urlInput.startsWith("http")) {
                                imageUris = imageUris + urlInput
                                contactImages[contactName] = imageUris
                            }
                            else
                            {
                                Toast.makeText(context, "Введите корректный URL", Toast.LENGTH_LONG).show()
                            }
                            urlInput = ""
                            showUrlDialog = false
                        }
                    ) {
                        Text("Добавить")
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            urlInput = ""
                            showUrlDialog = false
                        }
                    ) {
                        Text("Отмена")
                    }
                }
            )
        }

        Scaffold(
            topBar = {
              TopAppBar(
                  title = { Text(contactName) },
                  navigationIcon = {
                      IconButton(onClick = { navController.popBackStack() }) {
                          Icon(Icons.Default.ArrowBack, contentDescription = "Назад")
                      }
                  }
              )
            },
            floatingActionButton = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    FloatingActionButton(
                        onClick = { showUrlDialog = true }
                    ) {
                        Icon(Icons.Default.Public,
                            contentDescription = "Добавить из интернета")
                    }

                    FloatingActionButton(onClick = {
                        when {
                            ContextCompat.checkSelfPermission(context, mediaPermission) == PackageManager.PERMISSION_GRANTED -> {
                                imagePicker.launch("image/*")
                            }
                            else -> {
                                permissionLauncher.launch(mediaPermission)
                            }
                        }
                    }
                    ) {
                        Icon(Icons.Default.Add,
                            contentDescription = "Добавить из галереи")
                    }
                }
            }
        ) { padding ->
            val scrollState = rememberScrollState()

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(scrollState)
                    .padding(16.dp)
            ) {
                imageUris.forEach { uriString ->
                    AsyncImage(
                        model = uriString.toUri(),
                        contentDescription = null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }
    }
}