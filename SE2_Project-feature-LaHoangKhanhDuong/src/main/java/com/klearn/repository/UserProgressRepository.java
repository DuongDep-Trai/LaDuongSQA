package com.klearn.repository;

import com.klearn.model.UserProgress;
import com.klearn.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.List;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

@Repository
public interface UserProgressRepository extends JpaRepository<UserProgress, Long> {
    Optional<UserProgress> findByUser_UserIdAndLesson_LessonId(Long userId, Long lessonId);
    List<UserProgress> findByUser_UserId(Long userId);
    Optional<UserProgress> findByUser(User user);
    long countByUser_UserIdAndStatus(Long userId, String status);

    @Query("select up.lesson.lessonId from UserProgress up where up.user.userId = :userId and up.status = :status")
    List<Long> findLessonIdsByUserIdAndStatus(@Param("userId") Long userId, @Param("status") String status);
}
