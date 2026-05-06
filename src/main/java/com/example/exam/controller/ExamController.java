package com.example.exam.controller;

import com.example.exam.model.*;
import com.example.exam.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/exam")
public class ExamController {

    @Override
    public int hashCode() {
        final int prime = 31;
        int result = 1;
        result = prime * result + ((examRepository == null) ? 0 : examRepository.hashCode());
        result = prime * result + ((examResultRepository == null) ? 0 : examResultRepository.hashCode());
        result = prime * result + ((userRepository == null) ? 0 : userRepository.hashCode());
        result = prime * result + ((questionRepository == null) ? 0 : questionRepository.hashCode());
        result = prime * result + ((examAnswerRepository == null) ? 0 : examAnswerRepository.hashCode());
        return result;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj)
            return true;
        if (obj == null)
            return false;
        if (getClass() != obj.getClass())
            return false;
        ExamController other = (ExamController) obj;
        if (examRepository == null) {
            if (other.examRepository != null)
                return false;
        } else if (!examRepository.equals(other.examRepository))
            return false;
        if (examResultRepository == null) {
            if (other.examResultRepository != null)
                return false;
        } else if (!examResultRepository.equals(other.examResultRepository))
            return false;
        if (userRepository == null) {
            if (other.userRepository != null)
                return false;
        } else if (!userRepository.equals(other.userRepository))
            return false;
        if (questionRepository == null) {
            if (other.questionRepository != null)
                return false;
        } else if (!questionRepository.equals(other.questionRepository))
            return false;
        if (examAnswerRepository == null) {
            if (other.examAnswerRepository != null)
                return false;
        } else if (!examAnswerRepository.equals(other.examAnswerRepository))
            return false;
        return true;
    }

    @Autowired
    private ExamRepository examRepository;

    @Autowired
    private ExamResultRepository examResultRepository;

    @Autowired
    private UserRepository userRepository;


    @Autowired
    private QuestionRepository questionRepository;

    @Autowired
    private ExamAnswerRepository examAnswerRepository;

    @GetMapping("/{examId}")
    public String getExamPage(@PathVariable Long examId, Model model) {

        // 1. Get the currently logged-in student
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String currentUsername = authentication.getName(); // This is the email
        User student = userRepository.findByUsername(currentUsername)
                .orElseThrow(() -> new RuntimeException("Student not found"));
        model.addAttribute("student", student);

        // 2. Get the exam
        Exam exam = examRepository.findById(examId)
                .orElseThrow(() -> new IllegalArgumentException("Invalid exam Id:" + examId));
        model.addAttribute("exam", exam);

        // 3. Get the questions (force-load them)
        List<Question> questions = exam.getQuestions();
        questions.size(); // This forces the collection to load
        model.addAttribute("questions", questions);

        return "student/exam_page";
    }

    @PostMapping("/submit")
    public String submitExam(@RequestParam Long examId,
                             @RequestParam Map<String, String> submittedAnswers,
                             RedirectAttributes redirectAttributes) {

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String currentUsername = authentication.getName();
        User student = userRepository.findByUsername(currentUsername)
                .orElseThrow(() -> new RuntimeException("User not found"));

        Exam exam = examRepository.findById(examId)
                .orElseThrow(() -> new IllegalArgumentException("Invalid exam Id:" + examId));

        int totalMarks = 0;
        int scoreAchieved = 0;

        // Create the result object *before* the loop
        ExamResult result = new ExamResult();
        result.setStudent(student);
        result.setExam(exam);
        result.setSubmissionTime(LocalDateTime.now());


        // First, save the result to get an ID
        examResultRepository.save(result);

        // Loop through all questions in the exam
        for (Question question : exam.getQuestions()) {
            totalMarks += question.getMarks();
            String answerKey = "q_" + question.getId();

            int selectedOption = 0; // Default to 0 (unanswered)

            if (submittedAnswers.containsKey(answerKey)) {
                try {
                    selectedOption = Integer.parseInt(submittedAnswers.get(answerKey));
                } catch (NumberFormatException e) {
                    selectedOption = 0; // Handle invalid data just in case
                }

                if (selectedOption == question.getCorrectAnswer()) {
                    scoreAchieved += question.getMarks();
                }
            }


            ExamAnswer examAnswer = new ExamAnswer(result, question, selectedOption);
            examAnswerRepository.save(examAnswer);
            result.addAnswer(examAnswer);
        }

        // Now, update the result with the final score and save again
        result.setScoreAchieved(scoreAchieved);
        result.setTotalMarks(totalMarks);
        examResultRepository.save(result);

        // Pass data to the result page
        redirectAttributes.addFlashAttribute("score", scoreAchieved);
        redirectAttributes.addFlashAttribute("total", totalMarks);

        // Pass the result ID for the review button
        redirectAttributes.addFlashAttribute("resultId", result.getId());

        return "redirect:/student/result";
    }

    public ExamRepository getExamRepository() {
        return examRepository;
    }

    public void setExamRepository(ExamRepository examRepository) {
        this.examRepository = examRepository;
    }

    public ExamResultRepository getExamResultRepository() {
        return examResultRepository;
    }

    public void setExamResultRepository(ExamResultRepository examResultRepository) {
        this.examResultRepository = examResultRepository;
    }

    public UserRepository getUserRepository() {
        return userRepository;
    }

    public void setUserRepository(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public QuestionRepository getQuestionRepository() {
        return questionRepository;
    }

    public void setQuestionRepository(QuestionRepository questionRepository) {
        this.questionRepository = questionRepository;
    }

    public ExamAnswerRepository getExamAnswerRepository() {
        return examAnswerRepository;
    }

    public void setExamAnswerRepository(ExamAnswerRepository examAnswerRepository) {
        this.examAnswerRepository = examAnswerRepository;
    }
}

