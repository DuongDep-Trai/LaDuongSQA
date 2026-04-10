package com.klearn.controller;

import com.klearn.model.LessonResult;
import com.klearn.model.User;
import com.klearn.service.AuthService;
import com.klearn.repository.LessonRepository;
import com.klearn.repository.LessonResultRepository;
import com.klearn.repository.UserProgressRepository;
import com.klearn.repository.VocabWordRepository;
import com.klearn.repository.VocabularyRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.time.LocalDate;
import java.util.List;

@Controller
@RequiredArgsConstructor
public class DashboardController {

    private final AuthService authService;
    private final UserProgressRepository userProgressRepository;
    private final LessonRepository lessonRepository;
    private final LessonResultRepository lessonResultRepository;
    private final VocabularyRepository vocabularyRepository;
    private final VocabWordRepository vocabWordRepository;

    @GetMapping("/dashboard")
    public String viewDashboard(Model model, Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return "redirect:/auth/login";
        }

        User user = authService.findByEmail(authentication.getName());
        if (user == null) {
            return "redirect:/auth/login";
        }

        long totalLessons = lessonRepository.count();
        long completedLessons = userProgressRepository.countByUser_UserIdAndStatus(user.getUserId(), "completed");
        List<Long> completedLessonIds = userProgressRepository.findLessonIdsByUserIdAndStatus(user.getUserId(), "completed");
        long wordsLearned = completedLessonIds.isEmpty() ? 0 : vocabularyRepository.countByLesson_LessonIdIn(completedLessonIds);

        List<LessonResult> lessonResults = lessonResultRepository.findByUser_UserId(user.getUserId());
        int averageScore = lessonResults.isEmpty()
                ? 0
                : (int) Math.round(lessonResults.stream()
                .mapToInt(result -> result.getTotalScore() != null ? result.getTotalScore() : 0)
                .average()
                .orElse(0));
        int readingScore = lessonResults.isEmpty()
                ? 0
                : (int) Math.round(lessonResults.stream()
                .mapToInt(result -> result.getReadingScore() != null ? result.getReadingScore() : 0)
                .average()
                .orElse(0));
        int listeningScore = lessonResults.isEmpty()
                ? 0
                : (int) Math.round(lessonResults.stream()
                .mapToInt(result -> result.getListeningScore() != null ? result.getListeningScore() : 0)
                .average()
                .orElse(0));

        int lessonCompletionPct = totalLessons == 0 ? 0 : (int) Math.round((completedLessons * 100.0) / totalLessons);
        long totalWords = vocabWordRepository.count();
        int vocabPct = totalWords == 0 ? 0 : (int) Math.min(100, Math.round((wordsLearned * 100.0) / totalWords));
        int grammarPct = averageScore;
        int hangulPct = Math.min(100, lessonCompletionPct + (completedLessons > 0 ? 10 : 0));

        List<com.klearn.model.VocabWord> allWords = vocabWordRepository.findAll();
        com.klearn.model.VocabWord dailyWord = allWords.isEmpty()
                ? null
                : allWords.get(Math.floorMod(LocalDate.now().getDayOfYear(), allWords.size()));

        model.addAttribute("user", user);
        model.addAttribute("currentPage", "dashboard");
        model.addAttribute("wordsLearned", wordsLearned);
        model.addAttribute("completedLessons", completedLessons);
        model.addAttribute("averageScore", averageScore);
        model.addAttribute("lessonCompletionPct", lessonCompletionPct);
        model.addAttribute("hangulPct", hangulPct);
        model.addAttribute("vocabPct", vocabPct);
        model.addAttribute("grammarPct", grammarPct);
        model.addAttribute("listeningPct", listeningScore);
        model.addAttribute("readingPct", readingScore);
        model.addAttribute("dailyWord", dailyWord);
        return "pages/dashboard";
    }
    
    @GetMapping({"/", "/home"})
    public String index() {
        return "pages/index";
    }
}
