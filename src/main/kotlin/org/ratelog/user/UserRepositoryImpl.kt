package org.ratelog.user

import org.ratelog.Email
import org.ratelog.Lang
import org.ratelog.Role
import org.ratelog.Username
import org.springframework.stereotype.Repository
import kotlin.jvm.optionals.getOrNull

@Repository
class UserRepositoryImpl(
    private val userDAO: UserDAO,
    private val userFollowDAO: UserFollowDAO,
) : UserRepository {
    override fun findById(id: User.Id): User? =
        id.value.let(userDAO::findById).getOrNull()?.toDomain()

    override fun findByUsername(username: Username): User? =
        userDAO.findByUsername(username.value).getOrNull()?.toDomain()

    override fun findByEmail(email: Email): User? =
        userDAO.findByEmail(email.value).getOrNull()?.toDomain()

    override fun save(user: User): User {
        val saved = user.toEntity().let(userDAO::save)
        return saved.toDomain()
    }

    override fun findByUsernameContaining(username: Username): List<User> =
        userDAO.findByUsernameContaining(username.value).map { it.toDomain() }

    override fun findByUsernameContaining(username: Username, followerId: User.Id): List<User> =
        userDAO.findByUsernameContaining(username.value).map { it.toDomain() }

    override fun findFollowingByUserId(userId: User.Id): List<User> =
        userFollowDAO.findFollowingUsers(userId.value).map { it.toDomain() }

    override fun findFollowersByUserId(userId: User.Id): List<User> =
        userFollowDAO.findFollowersUsers(userId.value).map { it.toDomain() }

    override fun isFollowing(followerId: User.Id, followedId: User.Id): Boolean =
        userFollowDAO.findByFollowerIdAndFollowedId(followerId.value, followedId.value).isPresent

    override fun toggleFollow(followerId: User.Id, followedId: User.Id) {
        val existing = userFollowDAO.findByFollowerIdAndFollowedId(followerId.value, followedId.value).getOrNull()
        if (existing == null) {
            UserFollowEntity(followerId = followerId.value, followedId = followedId.value).let(userFollowDAO::save)
        } else {
            userFollowDAO.delete(existing)
        }
    }

    override fun findAll(): List<User> =
        userDAO.findAllOrdered().map { it.toDomain() }

    override fun deleteById(id: User.Id) {
        userDAO.deleteByIdRaw(id.value)
    }

    override fun updateRole(id: User.Id, role: Role) {
        userDAO.updateRoleRaw(id.value, role.name)
    }

    override fun updateCredentials(id: User.Id, username: Username, email: Email, passwordHash: String) {
        userDAO.updateCredentialsRaw(id.value, username.value, email.value, passwordHash)
    }

    private fun UserEntity.toDomain(): User =
        User(
            id = id!!.let { User.Id(it) },
            username = username.let(::Username),
            email = email.let(::Email),
            passwordHash = passwordHash,
            createdAtEpochMs = createdAtEpochMs,
            lang = Lang.valueOf(lang),
            metadataLang = Lang.valueOf(metadataLang),
            role = Role.valueOf(role),
        )

    private fun User.toEntity(): UserEntity =
        UserEntity(
            id = id?.value,
            username = username.value,
            email = email.value,
            passwordHash = passwordHash,
            createdAtEpochMs = createdAtEpochMs,
            lang = lang.name,
            metadataLang = metadataLang.name,
            role = role.name,
        )
}
