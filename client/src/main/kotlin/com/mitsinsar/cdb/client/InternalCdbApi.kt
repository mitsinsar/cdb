package com.mitsinsar.cdb.client

@RequiresOptIn(
    level = RequiresOptIn.Level.ERROR,
    message = "This is used by the cdb CLI; not part of the library's API.",
)
@Retention(AnnotationRetention.BINARY)
@Target(AnnotationTarget.CLASS, AnnotationTarget.FUNCTION, AnnotationTarget.PROPERTY, AnnotationTarget.TYPEALIAS)
annotation class InternalCdbApi
