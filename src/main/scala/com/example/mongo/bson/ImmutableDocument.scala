package com.example.mongo.bson

import scala.jdk.CollectionConverters.*

import org.bson.{BsonDocument, BsonValue}
import org.bson.BsonInvalidOperationException

/** Immutable wrapper around BsonDocument, behaving like a Scala collection. */
final class Document private (private val underlying: BsonDocument):

  def toBson: BsonDocument = underlying

  def get(key: String): Option[BsonValue] =
    Option(underlying.get(key))

  def apply(key: String): BsonValue =
    val v = underlying.get(key)
    if v == null then throw new NoSuchElementException(s"Key '$key' not found in Document")
    v

  def contains(key: String): Boolean =
    underlying.containsKey(key)

  def keys: Iterable[String] =
    underlying.keySet().asScala

  def values: Iterable[BsonValue] =
    underlying.values().asScala

  def iterator: Iterator[(String, BsonValue)] =
    underlying.entrySet().asScala.iterator.map(e => e.getKey -> e.getValue)

  // collection-like

  def foreach[U](f: ((String, BsonValue)) => U): Unit =
    iterator.foreach(f)

  def map[B](f: ((String, BsonValue)) => B): List[B] =
    iterator.map(f).toList

  def flatMap[B](f: ((String, BsonValue)) => IterableOnce[B]): List[B] =
    iterator.flatMap(f).toList

  def withFilter(p: ((String, BsonValue)) => Boolean): Document =
    filter(p)

  def filter(p: ((String, BsonValue)) => Boolean): Document =
    Document.fromIterator(iterator.filter(p))

  def updated(key: String, value: BsonValue): Document =
    val copy: BsonDocument = underlying.clone()
    copy.put(key, value)
    Document.fromBson(copy)

  def +(kv: (String, BsonValue)): Document =
    updated(kv._1, kv._2)

  def remove(key: String): Document =
    val copy: BsonDocument = underlying.clone()
    copy.remove(key)
    Document.fromBson(copy)

  override def toString: String = underlying.toJson

object Document:

  def empty: Document = new Document(new BsonDocument())

  def apply(fields: (String, BsonValue)*): Document =
    val doc = new BsonDocument()
    fields.foreach { case (k, v) => doc.put(k, v) }
    new Document(doc)

  def fromIterator(it: Iterator[(String, BsonValue)]): Document =
    apply(it.toSeq*)

  def fromBson(doc: BsonDocument): Document =
    new Document(doc)

  given BsonEncoder[Document] with
    def encode(d: Document): BsonValue = d.toBson

  given BsonDecoder[Document] with
    def decode(v: BsonValue): Document = v match
      case d: BsonDocument => Document.fromBson(d)
      case other           =>
        throw new BsonInvalidOperationException(s"Expected BsonDocument, got $other")
