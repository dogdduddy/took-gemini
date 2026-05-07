package com.dd.took.domain.model

enum class TaskStatus {
    BUFFERED,
    SCHEDULED,
    COMPLETED,
    DELETED,
}

enum class ParserType {
    LOCAL,
    LLM_FALLBACK,
    MANUAL,
}
