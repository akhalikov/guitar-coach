package guitarcoach.application

sealed class UseCaseException(override val message: String) : RuntimeException(message)

class EmptyJournalException : UseCaseException("The journal has no practice sessions, so nothing was changed.")
