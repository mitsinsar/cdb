package com.mitsinsar.cdb.integration

import org.w3c.dom.Element
import javax.xml.parsers.DocumentBuilderFactory

private const val DEPENDENCY_TAG = "dependency"

fun pomDependencies(pom: String): List<String> {
    val document = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(pom.byteInputStream())
    val dependencies = document.getElementsByTagName(DEPENDENCY_TAG)
    return (0 until dependencies.length).map { index -> coordinatesOf(dependencies.item(index) as Element) }
}

private fun coordinatesOf(dependency: Element): String =
    listOf("groupId", "artifactId", "version").joinToString(":") { tag ->
        dependency.getElementsByTagName(tag).item(0).textContent
    }
