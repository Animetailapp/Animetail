package dev.icerock.moko.resources

open class StringResource(
    val key: String,
    val defaultValue: String = key,
) {
    override fun equals(other: Any?): Boolean =
        this === other || (other is StringResource && key == other.key && defaultValue == other.defaultValue)

    override fun hashCode(): Int = 31 * key.hashCode() + defaultValue.hashCode()

    override fun toString(): String = "StringResource(key=$key)"
}
