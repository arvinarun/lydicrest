package com.lydicrest.app.data

import androidx.room.withTransaction
import java.util.UUID

class LibraryRepository(private val database: AppDatabase) {
    private val dao = database.dao()

    suspend fun setEnabled(id: String, enabled: Boolean) = database.withTransaction {
        val muscle = requireNotNull(dao.getCategory(id))
        dao.updateCategory(muscle.copy(enabled = enabled))
    }

    suspend fun saveCategory(existing: TargetCategory?, groupId: String, name: String, enabled: Boolean, anchor: Boolean, skill: Boolean) =
        database.withTransaction {
            require(name.isNotBlank())
            require(dao.getMuscleGroup(groupId) != null)
            if (existing == null) {
                dao.insertCategory(TargetCategory(
                    id = UUID.randomUUID().toString(),
                    muscleGroupId = groupId,
                    name = name.trim(),
                    weeklyMinimum = 0, enabled = enabled,
                    sortOrder = (dao.maxCategoryOrder(groupId) ?: -1) + 1,
                    isAnchor = anchor,
                    isSkill = skill,
                ))
            } else {
                dao.updateCategory(requireNotNull(dao.getCategory(existing.id)).copy(
                    muscleGroupId = groupId,
                    name = name.trim(),
                    enabled = enabled,
                    sortOrder = if (existing.muscleGroupId == groupId) existing.sortOrder else (dao.maxCategoryOrder(groupId) ?: -1) + 1,
                    isAnchor = anchor,
                    isSkill = skill,
                ))
            }
        }

    suspend fun saveExercise(existing: Exercise?, categoryId: String, name: String, measurement: String, weeklySets: Int) =
        database.withTransaction {
            require(name.isNotBlank())
            require(weeklySets >= 0)
            val target = requireNotNull(dao.getCategory(categoryId))
            if (existing == null) {
                dao.insertExercise(Exercise(
                    id = UUID.randomUUID().toString(),
                    categoryId = categoryId,
                    name = name.trim(),
                    defaultMeasurement = measurement,
                    weeklySets = weeklySets,
                    sortOrder = (dao.maxLibraryExerciseOrder(categoryId) ?: -1) + 1,
                ))
            } else {
                dao.updateExercise(existing.copy(
                    categoryId = categoryId,
                    name = name.trim(),
                    defaultMeasurement = measurement,
                    weeklySets = weeklySets,
                    sortOrder = if (existing.categoryId == categoryId) existing.sortOrder else (dao.maxLibraryExerciseOrder(categoryId) ?: -1) + 1,
                ))
            }
            if (target.weeklyMinimum == 0 && weeklySets > 0) dao.updateCategory(target.copy(enabled = true))
            dao.refreshMinimum(categoryId)
            if (existing != null && existing.categoryId != categoryId) dao.refreshMinimum(existing.categoryId)
        }
}

