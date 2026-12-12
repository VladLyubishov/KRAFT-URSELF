package com.example.nothingtotrain.ui.dayplan

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import com.example.nothingtotrain.ui.theme.AmberPrimary
import com.example.nothingtotrain.ui.theme.BorderSubtle

@Composable
fun SetGroupRow(
    group: SetGroupDraftUi,
    isEditing: Boolean,
    onSetsCountChange: (String) -> Unit,
    onRepsChange: (String) -> Unit,
    onWeightChange: (String) -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        if (isEditing) {
            val fieldColors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = AmberPrimary,
                unfocusedBorderColor = BorderSubtle,
                cursorColor = AmberPrimary
            )
            OutlinedTextField(
                value = group.setsCount,
                onValueChange = onSetsCountChange,
                modifier = Modifier.weight(1f),
                singleLine = true,
                colors = fieldColors,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )
            OutlinedTextField(
                value = group.reps,
                onValueChange = onRepsChange,
                modifier = Modifier.weight(1f),
                singleLine = true,
                colors = fieldColors,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )
            OutlinedTextField(
                value = group.weight,
                onValueChange = onWeightChange,
                modifier = Modifier.weight(1f),
                singleLine = true,
                colors = fieldColors,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
            )
            IconButton(
                onClick = onRemove,
                modifier = Modifier
                    .semantics { contentDescription = "Удалить подход" }
            ) { Text("✕") }
        } else {
            Text(group.setsCount, modifier = Modifier.weight(1f))
            Text(group.reps, modifier = Modifier.weight(1f))
            Text(
                "${group.weight} кг",
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Bold,
                color = AmberPrimary
            )
        }
    }
}
