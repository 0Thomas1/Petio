package dev.thomascheng.petio.petio.ui.sheets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogBathroomBottomSheet(
    onDismiss: () -> Unit,
    onSaveBathroom: (type: String, stoolScore: String?, hasAbnormality: Boolean) -> Unit
) {
    var type by remember { mutableStateOf("stool") }
    var stoolScore by remember { mutableStateOf("normal") }
    var hasAbnormality by remember { mutableStateOf(false) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 16.dp)
        ) {
            Text("Log Elimination", style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(16.dp))

            Text("Type", style = MaterialTheme.typography.labelMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("urine", "stool", "both").forEach { item ->
                    FilterChip(
                        selected = type == item,
                        onClick = { type = item },
                        label = { Text(item.replaceFirstChar { it.uppercase() }) }
                    )
                }
            }

            if (type == "stool" || type == "both") {
                Spacer(modifier = Modifier.height(16.dp))
                Text("Stool Consistency (Bristol Scale)", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("hard", "normal", "soft", "diarrhea").forEach { score ->
                        FilterChip(
                            selected = stoolScore == score,
                            onClick = { stoolScore = score },
                            label = { Text(score.replaceFirstChar { it.uppercase() }) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = hasAbnormality,
                        onCheckedChange = { hasAbnormality = it }
                    )
                    Text("Abnormality detected (blood, mucus, parasites)")
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
            Button(
                onClick = {
                    onSaveBathroom(type, if (type == "urine") null else stoolScore, hasAbnormality)
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Save Bathroom Log")
            }
        }
    }
}
