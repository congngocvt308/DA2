package com.cong.smartalarm.feature.quiz

data class QuizUiStateData(
    val questionPool: List<QuestionData> = emptyList(),
    val poolIndex: Int = 0,
    val targetCorrectAnswers: Int = 0,
    val correctlyAnsweredCount: Int = 0,
    val selectedAnswerId: Int? = null,
    val isAnswered: Boolean = false,
    val isFinished: Boolean = false,
    val timerProgress: Float = 1f,
    val isTimeOut: Boolean = false,
    val isLoading: Boolean = true,
    /** Số lần đã trả lời (cả đúng lẫn sai), hiện ở màn hoàn thành. */
    val attempts: Int = 0,
    /** Kết quả câu vừa trả lời; null khi chưa trả lời câu hiện tại. */
    val lastAnswerCorrect: Boolean? = null
)
