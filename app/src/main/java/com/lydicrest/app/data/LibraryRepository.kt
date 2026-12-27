package com.lydicrest.app.data

import androidx.room.withTransaction
import java.util.UUID

class LibraryRepository(private val database: AppDatabase) {
    private val dao = database.dao()

    suspend fun saveCategory(existing: TargetCategory?, groupId: String, name: String, minimum: Int, anchor: Boolean, skill: Boolean) =
        database.withTransaction {
            require(name.isNotBlank() && minimum >= 0)
            require(dao.getMuscleGroup(groupId) != null)
            if (existing == null) {
                dao.insertCategory(TargetCategory(
                    id = UUID.randomUUID().toString(),
                    muscleGroupId = groupId,
                    name = name.trim(),
                    weeklyMinimum = minimum,
                    sortOrder = (dao.maxCategoryOrder(groupId) ?: -1) + 1,
                    isAnchor = anchor,
                    isSkill = skill,
                ))
            } else {
                dao.updateCategory(existing.copy(
                    muscleGroupId = groupId,
                    name = name.trim(),
                    weeklyMinimum = minimum,
                    sortOrder = if (existing.muscleGroupId == groupId) existing.sortOrder else (dao.maxCategoryOrder(groupId) ?: -1) + 1,
                    isAnchor = anchor,
                    isSkill = skill,
                ))
            }
        }

    suspend fun saveExercise(existing: Exercise?, categoryId: String, name: String, measurement: String) =
        database.withTransaction {
            require(name.isNotBlank())
            require(dao.getCategory(categoryId)?.archived == false)
            if (existing == null) {
                dao.insertExercise(Exercise(
                    id = UUID.randomUUID().toString(),
                    categoryId = categoryId,
                    name = name.trim(),
                    defaultMeasurement = measurement,
                    sortOrder = (dao.maxLibraryExerciseOrder(categoryId) ?: -1) + 1,
                ))
            } else {
                dao.updateExercise(existing.copy(
                    categoryId = categoryId,
                    name = name.trim(),
                    defaultMeasurement = measurement,
                    sortOrder = if (existing.categoryId == categoryId) existing.sortOrder else (dao.maxLibraryExerciseOrder(categoryId) ?: -1) + 1,
                ))
            }
        }

    suspend fun setCategoryArchived(category: TargetCategory, archived: Boolean) {
        dao.updateCategory(category.copy(archived = archived))
    }

    suspend fun setExerciseArchived(exercise: Exercise, archived: Boolean) {
        dao.updateExercise(exercise.copy(archived = archived))
    }
}
