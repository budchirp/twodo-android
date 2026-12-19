package dev.cankolay.twodo.android.data.repository.api

import dev.cankolay.twodo.android.data.network.model.request.user.UpdateProfileRequestDto
import dev.cankolay.twodo.android.data.network.model.response.user.toDomain
import dev.cankolay.twodo.android.data.network.service.UserService
import dev.cankolay.twodo.android.domain.model.api.map
import dev.cankolay.twodo.android.domain.model.api.user.Gender
import dev.cankolay.twodo.android.domain.repository.api.UserRepository
import javax.inject.Inject

class UserRepositoryImpl
@Inject
constructor(
    private val userService: UserService
) : UserRepository {
    override suspend fun initialize() = userService.initialize().map { it.toDomain() }

    override suspend fun get() = userService.get().map { it.toDomain() }

    override suspend fun refreshProfile() = userService.refreshProfile().map { it.toDomain() }

    override suspend fun updateProfile(name: String, gender: Gender) =
        userService.updateProfile(
            dto = UpdateProfileRequestDto(
                name = name,
                gender = gender.value
            )
        ).map { it.toDomain() }
}
