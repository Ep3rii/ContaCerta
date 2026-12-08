package br.app.contacerta.data.files

import org.xmlpull.v1.XmlPullParser

/** Nome local da tag (sem prefixo de namespace, ex.: "x:row" → "row"). */
internal val XmlPullParser.local: String get() = name.substringAfter(':')

internal fun XmlPullParser.atributo(nome: String): String? =
    (0 until attributeCount).firstOrNull { getAttributeName(it).substringAfter(':') == nome }?.let { getAttributeValue(it) }
