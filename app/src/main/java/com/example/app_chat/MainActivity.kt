package com.example.app_chat
import android.content.Context
import androidx.compose.ui.platform.LocalContext
import java.util.UUID
import androidx.compose.ui.Alignment
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.shape.RoundedCornerShape
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    val userId = android.os.Build.MODEL
    private val db = FirebaseFirestore.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ChatScreen(db)
        }
    }
}

@Composable
fun ChatScreen(db: FirebaseFirestore) {

    val context = LocalContext.current

    val prefs = context.getSharedPreferences("chat_prefs", Context.MODE_PRIVATE)
    val userId = remember {
        var savedId = prefs.getString("userId", null)
        if (savedId == null) {
            savedId = java.util.UUID.randomUUID().toString()
            prefs.edit().putString("userId", savedId).apply()
        }
        savedId
    } ?: "unknown"

    var messageText by remember { mutableStateOf("") }
    val messages = remember { mutableStateListOf<Message>() }
    val listState = rememberLazyListState()

    // Realtime listener
    LaunchedEffect(Unit) {
        db.collection("messages")
            .orderBy("time")
            .addSnapshotListener { snapshot, _ ->
                if (snapshot != null) {
                    messages.clear()
                    for (doc in snapshot.documents) {
                        val msg = doc.toObject(Message::class.java)
                        if (msg != null) messages.add(msg)
                    }
                }
            }
    }

    // 🔥 TỰ ĐỘNG CUỘN XUỐNG CUỐI KHI CÓ TIN NHẮN MỚI
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp)
    ) {

        // DANH SÁCH TIN NHẮN
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            items(messages) { msg ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement =
                        if (msg.user == userId)
                            Arrangement.End
                        else
                            Arrangement.Start
                ) {
                    Box(
                        modifier = Modifier
                            .background(
                                color = if (msg.user == userId)
                                    Color(0xFFDCF8C6)
                                else
                                    Color(0xFFEDEDED),
                                shape = RoundedCornerShape(12.dp)
                            )
                            .padding(8.dp)
                    ) {
                        Text(msg.text)
                    }
                }
            }
        }
        Divider()

        // THANH NHẬP
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {

            TextField(
                value = messageText,
                onValueChange = { messageText = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("Nhập tin nhắn...") }
            )

            Spacer(modifier = Modifier.width(8.dp))

            Button(
                onClick = {
                    if (messageText.isNotBlank()) {
                        db.collection("messages").add(
                            mapOf(
                                "user" to userId,  // 🔥 sửa user cho đúng
                                "text" to messageText,
                                "time" to System.currentTimeMillis()
                            )
                        )
                        messageText = ""
                    }
                }
            ) {
                Text("Gửi")
            }
        }
    }
}