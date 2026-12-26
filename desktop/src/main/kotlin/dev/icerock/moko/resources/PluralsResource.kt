package dev.icerock.moko.resources

open class PluralsResource(
    val key: String,
) {
    override fun equals(other: Any?): Boolean =
        this === other || (other is PluralsResource && key == other.key)

    override fun hashCode(): Int = key.hashCode()

    override fun toString(): String = "PluralsResource(key=$key)"
}
