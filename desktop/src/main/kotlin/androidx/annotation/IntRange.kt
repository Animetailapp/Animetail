package androidx.annotation

@MustBeDocumented
@Retention(AnnotationRetention.BINARY)
@Target(
    AnnotationTarget.FUNCTION,
    AnnotationTarget.PROPERTY_GETTER,
    AnnotationTarget.PROPERTY_SETTER,
    AnnotationTarget.VALUE_PARAMETER,
    AnnotationTarget.FIELD,
    AnnotationTarget.LOCAL_VARIABLE,
    AnnotationTarget.ANNOTATION_CLASS,
)
annotation class IntRange(
    val from: Long = Long.MIN_VALUE,
    val to: Long = Long.MAX_VALUE,
    val fromInclusive: Boolean = true,
    val toInclusive: Boolean = true,
)
