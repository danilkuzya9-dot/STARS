package com.star.messenger

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import java.util.concurrent.TimeUnit
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val StarPurple = Color(0xFF7651D5)
private val StarBg = Color(0xFFF6F2FF)
private val db get() = FirebaseFirestore.getInstance()
private val auth get() = FirebaseAuth.getInstance()

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        currentActivity = this
        setContent { MaterialTheme { StarApp() } }
    }
    override fun onDestroy() { currentActivity = null; super.onDestroy() }
}

data class ChatItem(
    val id: String = "",
    val members: List<String> = emptyList(),
    val phones: List<String> = emptyList(),
    val lastMessage: String = "",
    val updatedAt: Long = 0L
)
data class MessageItem(
    val id: String = "",
    val senderId: String = "",
    val text: String = "",
    val createdAt: Long = 0L
)

@Composable
fun StarApp() {
    var user by remember { mutableStateOf(auth.currentUser) }
    var selectedChat by remember { mutableStateOf<ChatItem?>(null) }
    var error by remember { mutableStateOf("") }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { user = it.currentUser }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    if (user == null) {
        PhoneLogin(
            error = error,
            onSendCode = { phone, onCode ->
                val activity = currentActivity
                if (activity == null) { error = "Перезапустите приложение и попробуйте снова"; return@PhoneLogin }
                val activity = currentActivity
                if (activity == null) { error = "Перезапусти приложение"; return@PhoneLogin }
                val normalized = phone.trim()
                if (!normalized.matches(Regex("^\\+[1-9][0-9]{7,14}$"))) { error = "Введи номер в формате +7924..."; return@PhoneLogin }
                val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
                    override fun onVerificationCompleted(credential: com.google.firebase.auth.PhoneAuthCredential) {
                        auth.signInWithCredential(credential).addOnSuccessListener {
                            val u = auth.currentUser
                            if (u != null) db.collection("users").document(u.uid).set(mapOf("phoneNumber" to (u.phoneNumber ?: normalized), "createdAt" to System.currentTimeMillis()), com.google.firebase.firestore.SetOptions.merge())
                        }.addOnFailureListener { error = it.localizedMessage ?: "Ошибка входа" }
                    }
                    override fun onVerificationFailed(e: com.google.firebase.FirebaseException) { error = e.localizedMessage ?: "Не удалось отправить SMS" }
                    override fun onCodeSent(id: String, token: PhoneAuthProvider.ForceResendingToken) { onCode(id); error = "Код отправлен по SMS" }
                }
                try {
                    val options = PhoneAuthOptions.newBuilder(auth).setPhoneNumber(normalized)
                        .setTimeout(60L, TimeUnit.SECONDS).setActivity(activity).setCallbacks(callbacks).build()
                    PhoneAuthProvider.verifyPhoneNumber(options)
                } catch (e: Exception) { error = e.localizedMessage ?: "Ошибка отправки SMS" }
            },
            onVerify = { id, code ->
                if (id.isBlank() || code.length !in 4..8) { error = "Введи код из SMS"; return@PhoneLogin }
                val credential = PhoneAuthProvider.getCredential(id, code)
                auth.signInWithCredential(credential).addOnSuccessListener {
                    val u = auth.currentUser
                    if (u != null) db.collection("users").document(u.uid).set(mapOf("phoneNumber" to (u.phoneNumber ?: ""), "createdAt" to System.currentTimeMillis()), com.google.firebase.firestore.SetOptions.merge())
                }.addOnFailureListener { error = it.localizedMessage ?: "Неверный код" }
            }
        )
    } else if (selectedChat == null) {
        ChatListScreen(
            onOpen = { selectedChat = it },
            onSignOut = { auth.signOut() },
            onError = { error = it }
        )
    } else {
        ChatRoomScreen(
            chat = selectedChat!!,
            onBack = { selectedChat = null },
            onError = { error = it }
        )
    }
    if (error.isNotBlank()) {
        LaunchedEffect(error) { kotlinx.coroutines.delay(4500); error = "" }
        SnackbarHost(hostState = remember { SnackbarHostState() }, modifier = Modifier)
    }
}

private var currentActivity: android.app.Activity? = null

@Composable
fun PhoneLogin(error: String, onSendCode: (String, (String) -> Unit) -> Unit, onVerify: (String, String) -> Unit) {
    var phone by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var verificationId by remember { mutableStateOf("") }
    Column(
        Modifier.fillMaxSize().background(StarBg).padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("STAR", color = StarPurple, fontSize = 42.sp, fontWeight = FontWeight.Black)
        Text("Твои люди. Твои сообщения.", color = Color.DarkGray)
        Spacer(Modifier.height(28.dp))
        OutlinedTextField(phone, { phone = it }, label = { Text("Номер телефона") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        Button(onClick = { onSendCode(phone) { verificationId = it } }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = StarPurple)) { Text("Получить код") }
        OutlinedTextField(code, { code = it }, label = { Text("Код из SMS") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
        Button(onClick = { onVerify(verificationId, code) }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = StarPurple)) { Text("Войти") }
        if (error.isNotBlank()) Text(error, color = Color.Red, modifier = Modifier.padding(top = 12.dp))
    }
}

@Composable
fun ChatListScreen(onOpen: (ChatItem) -> Unit, onSignOut: () -> Unit, onError: (String) -> Unit) {
    val uid = auth.currentUser?.uid ?: return
    var chats by remember { mutableStateOf(listOf<ChatItem>()) }
    var showNew by remember { mutableStateOf(false) }
    var targetPhone by remember { mutableStateOf("") }

    DisposableEffect(uid) {
        val reg = db.collection("chats").whereArrayContains("members", uid)
            .addSnapshotListener { snap, e ->
                if (e != null) { onError(e.localizedMessage ?: "Ошибка загрузки чатов"); return@addSnapshotListener }
                chats = snap?.documents?.map { d ->
                    ChatItem(d.id, d.get("members") as? List<String> ?: emptyList(),
                        d.get("phones") as? List<String> ?: emptyList(),
                        d.getString("lastMessage") ?: "", d.getLong("updatedAt") ?: 0L)
                }?.sortedByDescending { it.updatedAt } ?: emptyList()
            }
        onDispose { reg.remove() }
    }

    Column(Modifier.fillMaxSize().background(StarBg)) {
        Row(Modifier.fillMaxWidth().background(StarPurple).padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("STAR", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            TextButton(onClick = onSignOut) { Text("Выйти", color = Color.White) }
        }
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Сообщения", fontSize = 23.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Button(onClick = { showNew = true }, colors = ButtonDefaults.buttonColors(containerColor = StarPurple)) { Text("+ Чат") }
        }
        if (chats.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Пока нет чатов.\nНажми «+ Чат», чтобы начать.", color = Color.Gray)
            }
        } else {
            LazyColumn {
                items(chats, key = { it.id }) { chat ->
                    val myPhone = auth.currentUser?.phoneNumber.orEmpty()
                    val other = chat.phones.firstOrNull { it != myPhone } ?: "Новый чат"
                    Row(Modifier.fillMaxWidth().clickable { onOpen(chat) }.padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(48.dp).background(StarPurple, RoundedCornerShape(24.dp)), contentAlignment = Alignment.Center) {
                            Text(other.takeLast(2), color = Color.White, fontWeight = FontWeight.Bold)
                        }
                        Column(Modifier.weight(1f).padding(start = 12.dp)) {
                            Text(other, fontWeight = FontWeight.SemiBold)
                            Text(chat.lastMessage.ifBlank { "Начните общение" }, color = Color.Gray, maxLines = 1)
                        }
                    }
                    HorizontalDivider()
                }
            }
        }
    }

    if (showNew) {
        AlertDialog(
            onDismissRequest = { showNew = false },
            title = { Text("Новый чат") },
            text = { OutlinedTextField(targetPhone, { targetPhone = it }, label = { Text("Телефон друга, +...") }) },
            confirmButton = {
                TextButton(onClick = {
                    val normalized = targetPhone.trim()
                    val me = auth.currentUser
                    if (me == null || normalized.isBlank()) { onError("Укажи номер телефона"); return@TextButton }
                    if (normalized == me.phoneNumber) { onError("Нельзя создать чат с самим собой"); return@TextButton }
                    db.collection("users").whereEqualTo("phoneNumber", normalized).limit(1).get()
                        .addOnSuccessListener { result ->
                            val other = result.documents.firstOrNull()
                            if (other == null) { onError("Пользователь не найден. Он должен хотя бы раз войти в STAR."); return@addOnSuccessListener }
                            val otherId = other.id
                            val members = listOf(me.uid, otherId).sorted()
                            val chatId = members.joinToString("_")
                            val data = mapOf("members" to members, "phones" to listOf(me.phoneNumber ?: "", normalized), "lastMessage" to "", "updatedAt" to System.currentTimeMillis())
                            db.collection("chats").document(chatId).set(data)
                                .addOnSuccessListener { showNew = false; targetPhone = "" }
                                .addOnFailureListener { onError(it.localizedMessage ?: "Не удалось создать чат") }
                        }.addOnFailureListener { onError(it.localizedMessage ?: "Ошибка поиска пользователя") }
                }) { Text("Создать", color = StarPurple) }
            },
            dismissButton = { TextButton(onClick = { showNew = false }) { Text("Отмена") } }
        )
    }
}

@Composable
fun ChatRoomScreen(chat: ChatItem, onBack: () -> Unit, onError: (String) -> Unit) {
    val uid = auth.currentUser?.uid ?: return
    var messages by remember { mutableStateOf(listOf<MessageItem>()) }
    var draft by remember { mutableStateOf("") }
    val otherPhone = chat.phones.firstOrNull { it != auth.currentUser?.phoneNumber } ?: "STAR"

    DisposableEffect(chat.id) {
        val reg = db.collection("chats").document(chat.id).collection("messages")
            .orderBy("createdAt", Query.Direction.ASCENDING)
            .addSnapshotListener { snap, e ->
                if (e != null) { onError(e.localizedMessage ?: "Ошибка сообщений"); return@addSnapshotListener }
                messages = snap?.documents?.map { d ->
                    MessageItem(d.id, d.getString("senderId") ?: "", d.getString("text") ?: "", d.getLong("createdAt") ?: 0L)
                } ?: emptyList()
            }
        onDispose { reg.remove() }
    }

    Column(Modifier.fillMaxSize().background(StarBg)) {
        Row(Modifier.fillMaxWidth().background(StarPurple).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "Назад", tint = Color.White) }
            Text(otherPhone, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
        }
        LazyColumn(Modifier.weight(1f).fillMaxWidth().padding(12.dp)) {
            items(messages, key = { it.id }) { msg ->
                val mine = msg.senderId == uid
                Row(Modifier.fillMaxWidth(), horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start) {
                    Column(Modifier.padding(vertical = 4.dp).background(if (mine) Color(0xFFE6DFFF) else Color.White, RoundedCornerShape(14.dp)).padding(10.dp).widthIn(max = 280.dp)) {
                        Text(msg.text)
                        Text(SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(msg.createdAt)), fontSize = 10.sp, color = Color.Gray, modifier = Modifier.align(Alignment.End))
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().background(Color.White).padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(draft, { draft = it }, modifier = Modifier.weight(1f), placeholder = { Text("Сообщение...") }, maxLines = 4)
            IconButton(onClick = {
                val text = draft.trim()
                if (text.isNotEmpty()) {
                    val now = System.currentTimeMillis()
                    val chatRef = db.collection("chats").document(chat.id)
                    val batch = db.batch()
                    val msgRef = chatRef.collection("messages").document()
                    batch.set(msgRef, mapOf("senderId" to uid, "text" to text, "createdAt" to now))
                    batch.update(chatRef, mapOf("lastMessage" to text, "updatedAt" to now))
                    batch.commit().addOnSuccessListener { draft = "" }
                        .addOnFailureListener { onError(it.localizedMessage ?: "Не удалось отправить сообщение") }
                }
            }) { Icon(Icons.Default.Send, contentDescription = "Отправить", tint = StarPurple) }
        }
    }
}
