package com.mb.mylove.ui.common

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.mb.mylove.R
import com.mb.mylove.data.db.PersonType

/** Chips for the suggested pet names plus a field for the user's own word. */
@Composable
fun PetNamePicker(type: PersonType, value: String, onValue: (String) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            type.petNames().forEach { name ->
                FilterChip(selected = value == name, onClick = { onValue(name) }, label = { Text(name) })
            }
        }
        OutlinedTextField(
            value = value,
            onValueChange = { onValue(it.take(MAX_PET_NAME)) },
            label = { Text(stringResource(R.string.pet_name)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

const val MAX_PET_NAME = 20
