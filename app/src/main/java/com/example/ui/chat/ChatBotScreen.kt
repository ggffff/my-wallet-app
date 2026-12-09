package com.example.ui.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Account
import com.example.data.model.Bill
import com.example.data.model.Goal
import com.example.data.model.Transaction
import com.example.data.repository.AiChatRepository
import com.example.data.repository.ChatMessage
import com.example.ui.theme.BrandGlow
import com.example.ui.theme.BrandPrimary
import com.example.util.AppLanguage
import com.example.util.LocalAppLanguage
import com.example.util.StringKeys
import com.example.util.appString
import kotlinx.coroutines.launch

@Composable
fun ChatBotScreen(
    accounts: List<Account>,
    transactions: List<Transaction>,
    goals: List<Goal>,
    bills: List<Bill>
) {
    val aiRepository = remember { AiChatRepository() }
    val coroutineScope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val isBangla = LocalAppLanguage.current == AppLanguage.BANGLA

    val messages = remember {
        mutableStateListOf(
            ChatMessage(
                text = if (isBangla) {
                    "হ্যালো! আমি আপনার My Wallet এআই আর্থিক সহকারী। আপনার আয়, খরচ, সঞ্চয় লক্ষ্য বা বিল সম্পর্কে যেকোনো প্রশ্ন করুন।"
                } else {
                    "Hello! I am your My Wallet AI Financial Advisor. Ask me anything about your income, spending, savings goals, or bill payments!"
                },
                isUser = false
            )
        )
    }

    var inputText by remember { mutableStateOf("") }
    var isGenerating by remember { mutableStateOf(false) }

    val quickQuestions = if (isBangla) {
        listOf(
            "আমার খরচের হিসাব কেমন?",
            "কীভাবে আরও টাকা সঞ্চয় করতে পারি?",
            "আমার আসন্ন বিলগুলো দেখুন",
            "সঞ্চয় লক্ষ্যে পৌঁছাতে কতদিন লাগবে?",
            "মোট আয় ও ব্যয়ের সারাংশ দিন"
        )
    } else {
        listOf(
            "Analyze my spending breakdown",
            "How can I save more money?",
            "Check my upcoming bills",
            "How long to reach my goals?",
            "Summarize my cash flow"
        )
    }

    val netBalance = remember(accounts) { accounts.sumOf { it.balance } }

    fun sendPrompt(query: String) {
        val trimmedQuery = query.trim()
        if (trimmedQuery.isBlank() || isGenerating) return
        val priorHistory = messages.toList()
        val userMsg = ChatMessage(text = trimmedQuery, isUser = true)
        messages.add(userMsg)
        inputText = ""
        isGenerating = true

        val assistantMsgId = java.util.UUID.randomUUID().toString()
        val assistantMsg = ChatMessage(id = assistantMsgId, text = "Thinking...", isUser = false)
        messages.add(assistantMsg)

        coroutineScope.launch {
            val contextSummary = aiRepository.buildFinancialContext(
                netBalance = netBalance,
                accounts = accounts,
                transactions = transactions,
                goals = goals,
                bills = bills
            )

            val accumulated = StringBuilder()
            var lastUiUpdateMs = 0L
            try {
                aiRepository.sendChatMessage(
                    userMessage = trimmedQuery,
                    history = priorHistory,
                    contextSummary = contextSummary
                ).collect { chunk ->
                    accumulated.append(chunk)
                    val now = android.os.SystemClock.uptimeMillis()
                    if (now - lastUiUpdateMs >= 50L) {
                        val index = messages.indexOfFirst { it.id == assistantMsgId }
                        if (index != -1) {
                            messages[index] = assistantMsg.copy(text = accumulated.toString())
                        }
                        lastUiUpdateMs = now
                    }
                }
                val finalIndex = messages.indexOfFirst { it.id == assistantMsgId }
                if (finalIndex != -1) {
                    val finalText = accumulated.toString().ifBlank {
                        "Unable to reach AI Advisor right now. Please check your internet connection or API configuration."
                    }
                    messages[finalIndex] = assistantMsg.copy(text = finalText)
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                val finalIndex = messages.indexOfFirst { it.id == assistantMsgId }
                if (finalIndex != -1) {
                    messages[finalIndex] = assistantMsg.copy(
                        text = e.localizedMessage ?: "AI Advisor encountered an unexpected error."
                    )
                }
            } finally {
                isGenerating = false
            }
        }
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("chatbot_screen")
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .background(BrandGlow.copy(alpha = 0.2f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = "AI",
                        tint = BrandGlow,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = appString(StringKeys.CHATBOT),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Powered by Gemini 3.8 Flash",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            IconButton(
                onClick = {
                    messages.clear()
                    messages.add(
                        ChatMessage(
                            text = "Chat cleared! How can I assist your wallet today?",
                            isUser = false
                        )
                    )
                }
            ) {
                Icon(
                    imageVector = Icons.Default.DeleteSweep,
                    contentDescription = "Clear Chat",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Suggested Inquiries Chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(
                items = quickQuestions,
                key = { it },
                contentType = { "quick_question" }
            ) { q ->
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .clickable { sendPrompt(q) }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = q,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        // Messages List
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(
                items = messages,
                key = { it.id },
                contentType = { if (it.isUser) "user_msg" else "bot_msg" }
            ) { msg ->
                ChatBubble(msg = msg)
            }
        }

        // Input Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                placeholder = { Text(appString(StringKeys.CHAT_PLACEHOLDER), fontSize = 13.sp) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("chat_input_field"),
                shape = RoundedCornerShape(20.dp),
                maxLines = 3
            )

            Spacer(modifier = Modifier.width(8.dp))

            IconButton(
                onClick = { sendPrompt(inputText) },
                enabled = inputText.isNotBlank() && !isGenerating,
                modifier = Modifier
                    .size(48.dp)
                    .background(
                        if (inputText.isNotBlank() && !isGenerating) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surfaceVariant,
                        CircleShape
                    )
                    .testTag("send_chat_button")
            ) {
                if (isGenerating) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Send",
                        tint = if (inputText.isNotBlank()) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun ChatBubble(msg: ChatMessage) {
    val isUser = msg.isUser
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        if (!isUser) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .background(BrandGlow.copy(alpha = 0.2f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = null,
                    tint = BrandGlow,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
        }

        Card(
            shape = RoundedCornerShape(
                topStart = 16.dp,
                topEnd = 16.dp,
                bottomStart = if (isUser) 16.dp else 4.dp,
                bottomEnd = if (isUser) 4.dp else 16.dp
            ),
            colors = CardDefaults.cardColors(
                containerColor = if (isUser) BrandPrimary else MaterialTheme.colorScheme.surfaceVariant
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            modifier = Modifier.fillMaxWidth(0.85f)
        ) {
            Text(
                text = msg.text,
                style = MaterialTheme.typography.bodyMedium,
                color = if (isUser) Color.White else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(12.dp)
            )
        }

        if (isUser) {
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
