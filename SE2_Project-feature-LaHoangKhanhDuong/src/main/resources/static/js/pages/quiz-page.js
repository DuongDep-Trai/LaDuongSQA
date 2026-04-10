(() => {
    const page = document.getElementById('page-quiz');
    if (!page) {
        return;
    }

    const bank = window.KLEARN_QUIZ_BANK || {};
    const setup = document.getElementById('quizSetup');
    const inProgress = document.getElementById('quizInProgress');
    const summary = document.getElementById('quizSummary');
    const questionNum = document.getElementById('quizQuestionNum');
    const scoreEl = document.getElementById('quizScore');
    const progressBar = document.getElementById('quizProgressBar');
    const questionText = document.getElementById('quizQText');
    const questionAudio = document.getElementById('quizQAudio');
    const answers = document.getElementById('quizAnswers');
    const result = document.getElementById('quizResult');
    const resultIcon = document.getElementById('quizResultIcon');
    const resultText = document.getElementById('quizResultText');
    const nextBtn = document.getElementById('quizNextBtn');
    const scoreCircle = document.getElementById('scoreCircle');
    const summaryScore = document.getElementById('qsScoreText');
    const summaryDetail = document.getElementById('qsDetail');

    const state = {
        type: '',
        questions: [],
        index: 0,
        correct: 0
    };

    function shuffle(array) {
        const copy = [...array];
        for (let i = copy.length - 1; i > 0; i -= 1) {
            const j = Math.floor(Math.random() * (i + 1));
            [copy[i], copy[j]] = [copy[j], copy[i]];
        }
        return copy;
    }

    function resetUI() {
        setup.style.display = 'block';
        inProgress.style.display = 'none';
        summary.style.display = 'none';
    }

    function normalizeQuestions(type) {
        if (type === 'mixed') {
            const merged = Object.entries(bank)
                .filter(([key]) => key !== 'mixed')
                .flatMap(([, value]) => value || []);
            return shuffle(merged).slice(0, 10);
        }
        return shuffle(bank[type] || []).slice(0, 10);
    }

    function renderQuestion() {
        const question = state.questions[state.index];
        if (!question) {
            return;
        }

        questionNum.textContent = `Cau ${state.index + 1}/${state.questions.length}`;
        scoreEl.textContent = `Diem: ${state.correct}`;
        progressBar.style.width = `${((state.index + 1) / state.questions.length) * 100}%`;
        questionText.textContent = question.text;
        questionAudio.style.display = question.audio ? 'block' : 'none';
        result.style.display = 'none';
        nextBtn.style.display = 'none';

        answers.innerHTML = '';
        question.options.forEach((option, optionIndex) => {
            const button = document.createElement('button');
            button.type = 'button';
            button.className = 'quiz-answer';
            button.innerHTML = `<span class="answer-letter">${String.fromCharCode(65 + optionIndex)}</span><span>${option}</span>`;
            button.addEventListener('click', () => checkAnswer(button, option));
            answers.appendChild(button);
        });
    }

    function checkAnswer(button, selected) {
        const question = state.questions[state.index];
        const correct = selected === question.answer;
        if (correct) {
            state.correct += 1;
        }

        [...answers.querySelectorAll('.quiz-answer')].forEach((item) => {
            item.disabled = true;
            const label = item.querySelector('span:last-child')?.textContent;
            if (label === question.answer) {
                item.classList.add('correct');
            }
        });

        if (!correct) {
            button.classList.add('incorrect');
        }

        scoreEl.textContent = `Diem: ${state.correct}`;
        result.style.display = 'block';
        resultIcon.textContent = correct ? '✓' : '✕';
        resultText.textContent = correct ? 'Chinh xac!' : `Dap an dung: ${question.answer}`;
        nextBtn.style.display = 'inline-flex';
    }

    function showSummary() {
        const pct = state.questions.length ? Math.round((state.correct / state.questions.length) * 100) : 0;
        inProgress.style.display = 'none';
        summary.style.display = 'flex';
        summaryScore.textContent = `${pct}%`;
        summaryDetail.textContent = `${state.correct}/${state.questions.length} cau dung`;

        const circumference = 2 * Math.PI * 54;
        const offset = circumference - ((pct / 100) * circumference);
        scoreCircle.style.strokeDashoffset = offset;
    }

    window.startQuiz = function startQuiz(type) {
        state.type = type;
        state.questions = normalizeQuestions(type);
        state.index = 0;
        state.correct = 0;

        if (!state.questions.length) {
            window.showToast('Chua co du lieu quiz cho muc nay.', 'info');
            return;
        }

        setup.style.display = 'none';
        inProgress.style.display = 'block';
        summary.style.display = 'none';
        renderQuestion();
    };

    window.playQuizAudio = function playQuizAudio() {
        const question = state.questions[state.index];
        if (question?.audio) {
            window.playKorean(question.audio);
        }
    };

    window.nextQuizQuestion = function nextQuizQuestion() {
        state.index += 1;
        if (state.index >= state.questions.length) {
            showSummary();
            return;
        }
        renderQuestion();
    };

    window.restartQuiz = function restartQuiz() {
        window.startQuiz(state.type || 'mixed');
    };

    window.backToQuizSetup = function backToQuizSetup() {
        resetUI();
    };

    resetUI();
})();
