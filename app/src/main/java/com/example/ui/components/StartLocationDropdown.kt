package com.example.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddLocationAlt
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.routing.ResolvedStartOption
import com.example.routing.StartOptionSource
import com.example.ui.theme.ReturnEmerald

@Composable
fun StartLocationDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    options: List<ResolvedStartOption>,
    activeOptionId: String,
    onSelectOption: (ResolvedStartOption) -> Unit,
    onRequestSaveNewStart: (() -> Unit)? = null,
) {
    val grouped = linkedMapOf(
        StartOptionSource.SELECTED_POSITION to "SELECTED ON FLOORPLAN",
        StartOptionSource.SAVED_START to "SAVED START LOCATIONS",
        StartOptionSource.DEPARTMENT to "CUSTOM DEPARTMENTS",
        StartOptionSource.FLOOR_ELEMENT to "FLOORPLAN ELEMENTS",
        StartOptionSource.DEFAULT_FALLBACK to "DEFAULT",
    )

    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        modifier = Modifier.widthIn(min = 240.dp, max = 330.dp),
    ) {
        var needsDivider = false
        grouped.forEach { (source, headerTitle) ->
            val sectionOptions = options.filter { it.source == source }
            if (sectionOptions.isNotEmpty()) {
                if (needsDivider) {
                    HorizontalDivider()
                }
                needsDivider = true
                Text(
                    text = headerTitle,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                )
                sectionOptions.forEach { option ->
                    val isSelected = option.id == activeOptionId
                    val icon = when (option.source) {
                        StartOptionSource.SELECTED_POSITION -> Icons.Rounded.MyLocation
                        StartOptionSource.SAVED_START -> Icons.Rounded.Place
                        StartOptionSource.DEPARTMENT -> Icons.Rounded.Category
                        StartOptionSource.FLOOR_ELEMENT -> Icons.Rounded.GridView
                        StartOptionSource.DEFAULT_FALLBACK -> Icons.Rounded.MyLocation
                    }
                    DropdownMenuItem(
                        leadingIcon = {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (isSelected) ReturnEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                        trailingIcon = if (isSelected) {
                            {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Selected start",
                                    tint = ReturnEmerald,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        } else {
                            null
                        },
                        text = {
                            Column {
                                Text(
                                    text = option.label,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = option.detail,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        },
                        onClick = {
                            onSelectOption(option)
                            onDismissRequest()
                        },
                        modifier = Modifier.testTag("start_option_${option.id}"),
                    )
                }
            }
        }

        if (onRequestSaveNewStart != null) {
            HorizontalDivider()
            DropdownMenuItem(
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.AddLocationAlt,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                },
                text = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(
                            text = "Save Active Point as Start...",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                },
                onClick = {
                    onDismissRequest()
                    onRequestSaveNewStart()
                },
                modifier = Modifier.testTag("save_new_start_menu_item"),
            )
        }
    }
}
