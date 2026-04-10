package com.klearn.controller;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.klearn.model.Course;
import com.klearn.model.HangulCharacter;
import com.klearn.model.Lesson;
import com.klearn.model.SpeakingExercise;
import com.klearn.model.User;
import com.klearn.model.UserProgress;
import com.klearn.model.VocabWord;
import com.klearn.repository.CourseRepository;
import com.klearn.repository.GrammarLessonRepository;
import com.klearn.repository.HangulCharacterRepository;
import com.klearn.repository.LessonRepository;
import com.klearn.repository.SpeakingExerciseRepository;
import com.klearn.repository.UserProgressRepository;
import com.klearn.repository.VocabularyRepository;
import com.klearn.repository.VocabWordRepository;
import com.klearn.service.AuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
@RequiredArgsConstructor
public class PageController {

    private final AuthService authService;
    private final UserProgressRepository userProgressRepository;
    private final HangulCharacterRepository hangulCharacterRepository;
    private final GrammarLessonRepository grammarLessonRepository;
    private final VocabWordRepository vocabWordRepository;
    private final LessonRepository lessonRepository;
    private final CourseRepository courseRepository;
    private final SpeakingExerciseRepository speakingExerciseRepository;
    private final VocabularyRepository vocabularyRepository;
    private final ObjectMapper objectMapper;

    @GetMapping("/legacy-home")
    public String home() {
        return "redirect:/dashboard";
    }

    @GetMapping("/dashboard-legacy")
    public String dashboard(Authentication auth, Model model) {
        addUserToModel(auth, model);
        model.addAttribute("currentPage", "dashboard");
        return "pages/dashboard";
    }

    @GetMapping("/hangul")
    public String hangul(Authentication auth, Model model) {
        addUserToModel(auth, model);
        model.addAttribute("currentPage", "hangul");
        model.addAttribute("consonants", hangulCharacterRepository.findByTypeOrderByIdAsc("consonants"));
        model.addAttribute("vowels", hangulCharacterRepository.findByTypeOrderByIdAsc("vowels"));
        model.addAttribute("doubleConsonants", hangulCharacterRepository.findByTypeOrderByIdAsc("double"));
        model.addAttribute("compoundVowels", hangulCharacterRepository.findByTypeOrderByIdAsc("compound"));
        return "pages/hangul";
    }

    @GetMapping("/grammar")
    public String grammar(Authentication auth, Model model) {
        addUserToModel(auth, model);
        model.addAttribute("currentPage", "grammar");
        model.addAttribute("grammarLessons", grammarLessonRepository.findAll());
        return "pages/grammar";
    }

    @GetMapping("/speaking")
    public String speaking(Authentication auth, Model model) {
        return "redirect:/courses";
    }

    @GetMapping("/reading")
    public String reading(Authentication auth, Model model) {
        return "redirect:/courses";
    }

    @GetMapping("/flashcards")
    public String flashcards(Authentication auth, Model model) {
        addUserToModel(auth, model);
        model.addAttribute("currentPage", "flashcards");
        var lessons = lessonRepository.findAll().stream()
                .sorted(java.util.Comparator
                        .comparing((Lesson lesson) -> lesson.getCourse() != null ? lesson.getCourse().getCourseId() : 0L)
                        .thenComparing(Lesson::getOrderIndex))
                .toList();

        Long selectedLessonId = lessons.isEmpty() ? null : lessons.get(0).getLessonId();
        java.util.Map<Long, java.util.List<java.util.Map<String, Object>>> decks = new java.util.LinkedHashMap<>();
        for (Lesson lesson : lessons) {
            java.util.List<java.util.Map<String, Object>> cards = vocabularyRepository.findByLesson_LessonId(lesson.getLessonId())
                    .stream()
                    .map(vocabulary -> java.util.Map.<String, Object>of(
                            "hangul", vocabulary.getHangul(),
                            "romanization", vocabulary.getRomanization() != null ? vocabulary.getRomanization() : "",
                            "meaning", vocabulary.getMeaning(),
                            "exampleSentence", vocabulary.getExampleSentence() != null ? vocabulary.getExampleSentence() : "",
                            "audioUrl", vocabulary.getAudioUrl() != null ? vocabulary.getAudioUrl() : ""
                    ))
                    .toList();
            decks.put(lesson.getLessonId(), cards);
        }

        model.addAttribute("flashcardLessons", lessons);
        model.addAttribute("selectedLessonId", selectedLessonId);
        model.addAttribute("flashcardDecksJson", writeJson(decks));
        return "pages/flashcards";
    }

    @GetMapping("/quiz")
    public String quiz(Authentication auth, Model model) {
        addUserToModel(auth, model);
        model.addAttribute("currentPage", "quiz");
        model.addAttribute("quizDataJson", buildQuizDataJson());
        return "pages/quiz";
    }

    @GetMapping("/studyroom")
    public String studyroom(Authentication auth, Model model) {
        addUserToModel(auth, model);
        model.addAttribute("currentPage", "studyroom");
        return "pages/studyroom";
    }

    @GetMapping("/speaking-room")
    public String speakingRoom(Authentication auth, Model model) {
        addUserToModel(auth, model);
        model.addAttribute("currentPage", "speaking-room");
        return "speaking-room/index";
    }

    @GetMapping("/roadmap")
    public String roadmap(Authentication auth, Model model) {
        addUserToModel(auth, model);
        model.addAttribute("currentPage", "roadmap");
        var roadmap = courseRepository.findAll().stream()
                .map(course -> java.util.Map.of(
                        "course", course,
                        "lessons", lessonRepository.findByCourse_CourseIdOrderByOrderIndexAsc(course.getCourseId())
                ))
                .toList();
        model.addAttribute("roadmapCourses", roadmap);
        return "pages/roadmap";
    }

    private String buildQuizDataJson() {
        java.util.Map<String, Object> quizBank = new java.util.LinkedHashMap<>();

        var vocabQuestions = buildVocabQuizQuestions(vocabWordRepository.findAll());
        var hangulQuestions = buildHangulQuizQuestions(hangulCharacterRepository.findAll());
        var grammarQuestions = buildGrammarQuizQuestions(grammarLessonRepository.findAll());
        var listeningQuestions = buildListeningQuizQuestions(speakingExerciseRepository.findAll());

        quizBank.put("vocab", vocabQuestions);
        quizBank.put("hangul", hangulQuestions);
        quizBank.put("grammar", grammarQuestions);
        quizBank.put("listening", listeningQuestions);

        try {
            return objectMapper.writeValueAsString(quizBank);
        } catch (JsonProcessingException e) {
            return "{}";
        }
    }

    private java.util.List<java.util.Map<String, Object>> buildVocabQuizQuestions(java.util.List<VocabWord> words) {
        java.util.List<java.util.Map<String, Object>> questions = new java.util.ArrayList<>();
        java.util.List<String> meanings = words.stream().map(VocabWord::getVi).distinct().toList();

        for (VocabWord word : words.stream().limit(12).toList()) {
            java.util.List<String> options = new java.util.ArrayList<>();
            options.add(word.getVi());
            meanings.stream()
                    .filter(value -> !value.equals(word.getVi()))
                    .limit(3)
                    .forEach(options::add);
            java.util.Collections.shuffle(options);

            questions.add(java.util.Map.of(
                    "text", "\"" + word.getKr() + "\" co nghia la gi?",
                    "options", options,
                    "answer", word.getVi(),
                    "audio", ""
            ));
        }

        return questions;
    }

    private java.util.List<java.util.Map<String, Object>> buildHangulQuizQuestions(java.util.List<HangulCharacter> characters) {
        java.util.List<java.util.Map<String, Object>> questions = new java.util.ArrayList<>();
        java.util.List<String> romans = characters.stream().map(HangulCharacter::getRoman).distinct().toList();

        for (HangulCharacter character : characters.stream().limit(12).toList()) {
            java.util.List<String> options = new java.util.ArrayList<>();
            options.add(character.getRoman());
            romans.stream()
                    .filter(value -> !value.equals(character.getRoman()))
                    .limit(3)
                    .forEach(options::add);
            java.util.Collections.shuffle(options);

            questions.add(java.util.Map.of(
                    "text", "Ky tu \"" + character.getCharValue() + "\" phat am la gi?",
                    "options", options,
                    "answer", character.getRoman(),
                    "audio", ""
            ));
        }

        return questions;
    }

    private java.util.List<java.util.Map<String, Object>> buildGrammarQuizQuestions(java.util.List<com.klearn.model.GrammarLesson> lessons) {
        java.util.List<java.util.Map<String, Object>> questions = new java.util.ArrayList<>();

        for (var lesson : lessons.stream().limit(8).toList()) {
            java.util.List<String> options = new java.util.ArrayList<>();
            options.add(lesson.getTitle());
            lessons.stream()
                    .map(com.klearn.model.GrammarLesson::getTitle)
                    .filter(title -> !title.equals(lesson.getTitle()))
                    .limit(3)
                    .forEach(options::add);
            java.util.Collections.shuffle(options);

            questions.add(java.util.Map.of(
                    "text", "Bai ngu phap nao giai thich: " + lesson.getDesc(),
                    "options", options,
                    "answer", lesson.getTitle(),
                    "audio", ""
            ));
        }

        return questions;
    }

    private java.util.List<java.util.Map<String, Object>> buildListeningQuizQuestions(java.util.List<SpeakingExercise> prompts) {
        java.util.List<java.util.Map<String, Object>> questions = new java.util.ArrayList<>();
        java.util.List<String> meanings = prompts.stream().map(SpeakingExercise::getVi).distinct().toList();

        for (SpeakingExercise prompt : prompts.stream().limit(10).toList()) {
            java.util.List<String> options = new java.util.ArrayList<>();
            options.add(prompt.getVi());
            meanings.stream()
                    .filter(value -> !value.equals(prompt.getVi()))
                    .limit(3)
                    .forEach(options::add);
            java.util.Collections.shuffle(options);

            questions.add(java.util.Map.of(
                    "text", "Nghe va chon nghia dung:",
                    "options", options,
                    "answer", prompt.getVi(),
                    "audio", prompt.getKr()
            ));
        }

        return questions;
    }

    private String writeJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            return "{}";
        }
    }

    /**
     * Adds the current user info and progress to the model for layout rendering.
     */
    private void addUserToModel(Authentication auth, Model model) {
        if (auth != null) {
            User user = authService.findByEmail(auth.getName());
            if (user != null) {
                model.addAttribute("user", user);
                UserProgress progress = userProgressRepository.findByUser(user).orElse(null);
                model.addAttribute("progress", progress);
            }
        }
    }
}
