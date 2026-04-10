(() => {
    const page = document.getElementById('page-flashcards');
    if (!page) {
        return;
    }

    const decks = window.KLEARN_FLASHCARD_DECKS || {};
    const select = document.getElementById('lessonSelect');
    const card = document.getElementById('flashcard');
    const cardWord = document.getElementById('flashcardWord');
    const cardRoman = document.getElementById('flashcardRoman');
    const cardMeaning = document.getElementById('flashcardMeaning');
    const cardExample = document.getElementById('flashcardExample');
    const progressFill = document.getElementById('progressFill');
    const progressText = document.getElementById('progressText');
    const emptyState = document.getElementById('flashcardEmpty');

    const state = {
        lessonId: select?.value || '',
        index: 0,
        flipped: false
    };

    function currentDeck() {
        return decks[state.lessonId] || [];
    }

    function render() {
        const deck = currentDeck();
        const item = deck[state.index];

        if (!deck.length || !item) {
            card.hidden = true;
            emptyState.hidden = false;
            progressFill.style.width = '0%';
            progressText.textContent = '0 / 0';
            return;
        }

        card.hidden = false;
        emptyState.hidden = true;
        card.classList.toggle('flipped', state.flipped);
        cardWord.textContent = item.hangul || '-';
        cardRoman.textContent = item.romanization || '';
        cardMeaning.textContent = item.meaning || '';
        cardExample.textContent = item.exampleSentence || 'Chua co cau vi du cho the nay.';
        card.dataset.audioText = item.hangul || '';
        card.dataset.audioUrl = item.audioUrl || '';

        const pct = ((state.index + 1) / deck.length) * 100;
        progressFill.style.width = `${pct}%`;
        progressText.textContent = `${state.index + 1} / ${deck.length}`;
    }

    function setLesson(lessonId) {
        state.lessonId = lessonId;
        state.index = 0;
        state.flipped = false;
        render();
    }

    window.flipFlashcard = function flipFlashcard() {
        if (!currentDeck().length) {
            return;
        }
        state.flipped = !state.flipped;
        render();
    };

    window.nextFlashcard = function nextFlashcard() {
        const deck = currentDeck();
        if (!deck.length) {
            return;
        }
        state.index = (state.index + 1) % deck.length;
        state.flipped = false;
        render();
    };

    window.prevFlashcard = function prevFlashcard() {
        const deck = currentDeck();
        if (!deck.length) {
            return;
        }
        state.index = (state.index - 1 + deck.length) % deck.length;
        state.flipped = false;
        render();
    };

    window.playFlashcardAudio = function playFlashcardAudio() {
        const text = card.dataset.audioText || '';
        const audioUrl = card.dataset.audioUrl || '';
        if (audioUrl) {
            new Audio(audioUrl).play().catch(() => window.playKorean(text));
            return;
        }
        window.playKorean(text);
    };

    select?.addEventListener('change', (event) => {
        setLesson(event.target.value);
    });

    document.addEventListener('keydown', (event) => {
        if (!page.contains(document.activeElement) && document.activeElement?.tagName === 'SELECT') {
            return;
        }
        if (event.key === 'ArrowRight') {
            window.nextFlashcard();
        } else if (event.key === 'ArrowLeft') {
            window.prevFlashcard();
        } else if (event.key === ' ') {
            event.preventDefault();
            window.flipFlashcard();
        }
    });

    render();
})();
