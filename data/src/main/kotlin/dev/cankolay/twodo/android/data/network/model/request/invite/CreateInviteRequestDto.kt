package dev.cankolay.twodo.android.data.network.model.request.invite

import kotlinx.serialization.Serializable

@Serializable
data class CreateInviteRequestDto(
    val username: String
)