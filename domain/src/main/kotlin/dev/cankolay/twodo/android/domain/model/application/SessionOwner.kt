package dev.cankolay.twodo.android.domain.model.application

import dev.cankolay.twodo.android.domain.model.api.user.User

data class SessionOwner(val userId: String, val coupleId: String?, val memberIds: Set<String>)

val User.sessionOwner: SessionOwner
    get() = SessionOwner(id, couple?.id, couple?.users.orEmpty().map { it.id }.toSet())
