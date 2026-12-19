package com.auradock.ui.ben

import androidx.compose.runtime.Composable
import com.auradock.R
import com.auradock.ben.BenCard
import com.auradock.ben.BenText
import com.auradock.ben.BenUiState
import com.auradock.ui.preview.PreviewPortrait
import com.auradock.ui.theme.AuraDockTheme

/** Ben's sheet with an answer and an Undo card. */
@PreviewPortrait
@Composable
private fun BenFull() = AuraDockTheme {
    BenSheet(
        BenUiState(open = true, micAvailable = true, heard = "start a timer for 25 minutes", card = BenCard.Undo(BenText.of(R.string.ben_timer_started, 25))),
        BenActions()
    )
}

/** Nothing asked yet: Ben says what he can do. */
@PreviewPortrait
@Composable
private fun BenEmpty() = AuraDockTheme {
    BenSheet(BenUiState(open = true, micAvailable = true, reply = BenText.of(R.string.ben_intro)), BenActions())
}

/** The microphone is not allowed yet and no card has been shown: the text field still works, and the card asks in words first. */
@PreviewPortrait
@Composable
private fun BenPermissionMissing() = AuraDockTheme {
    BenSheet(
        BenUiState(open = true, micAvailable = true, heard = "call Mum", card = BenCard.Allow(BenText.of(R.string.ben_contacts_why), BenText.of(R.string.ben_contacts_allow), forContacts = true)),
        BenActions()
    )
}

/** A call waits for a tap. */
@PreviewPortrait
@Composable
private fun BenConfirmCall() = AuraDockTheme {
    BenSheet(
        BenUiState(open = true, heard = "call Maya", card = BenCard.Confirm(BenText.of(R.string.ben_call_ask, "Maya Chen"), BenText.of(R.string.ben_call_confirm), com.auradock.ben.BenCommand.CallContact("Maya"))),
        BenActions()
    )
}
