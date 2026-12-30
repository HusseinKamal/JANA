package com.hussein.jana.feature.home.tabs.courses.data.repository

import com.hussein.jana.feature.home.activeteacher.domain.repository.ActiveTeacherRepository
import com.hussein.jana.feature.home.tabs.courses.data.local.CourseCatalogStore
import com.hussein.jana.feature.home.tabs.courses.data.mock.MockCourseData
import com.hussein.jana.feature.home.tabs.courses.domain.model.Course
import com.hussein.jana.feature.home.tabs.courses.domain.model.CourseUnit
import com.hussein.jana.feature.home.tabs.courses.domain.model.Money
import com.hussein.jana.feature.home.tabs.courses.domain.repository.CourseRepository
import com.hussein.jana.feature.home.tabs.teacher.data.remote.TeacherTabApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow

class CourseRepositoryImpl(
    private val store: CourseCatalogStore,
    private val api: TeacherTabApi,
    private val activeTeacherRepository: ActiveTeacherRepository,
) : CourseRepository {

    override suspend fun getCourses(): Result<List<Course>> = runCatching {
        val teacherId = activeTeacherRepository.getActiveTeacherProfileId().getOrThrow()
        val page = api.getTeacherCourses(teacherId, 0, 50)
        val courses = page.content.map { dto ->
            Course(
                id = dto.id,
                title = dto.title,
                description = dto.level ?: "General Course",
                imageUrl = dto.thumbnailUrl,
                totalLessons = 10,
                completedLessons = 0,
                subjects = listOf("Mathematics"),
                isSubscribed = false,
                price = if (dto.price != null) Money(dto.price, dto.currency ?: "EGP") else null,
            )
        }
        courses
    }

    override suspend fun getCourseDetail(courseId: String): Result<Course> {
        val courses = getCourses().getOrNull() ?: store.courses.value
        val course = courses.firstOrNull { it.id == courseId } ?: store.find(courseId)
            ?: return Result.failure(NoSuchElementException("Course $courseId not found"))
        return Result.success(course)
    }

    override suspend fun getCourseUnits(courseId: String): Result<List<CourseUnit>> {
        delay(300)
        val course = store.find(courseId)
        val completed = if (course?.isSubscribed == true) course.completedLessons else 0
        return Result.success(MockCourseData.mockUnitsFor(courseId, completedLessons = completed))
    }

    override fun observeCourses(): Flow<List<Course>> = store.courses
}
