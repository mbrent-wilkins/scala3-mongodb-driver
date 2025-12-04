package com.example.mongo.bson

import scala.jdk.CollectionConverters.*

import org.bson.{BsonDocument, BsonValue}
import org.bson.BsonInvalidOperationException

/** Mutable wrapper around BsonDocument with collection-like operations. */
final class MutableDocument private (private val underlying: BsonDocument):

  def toBson: BsonDocument = underlying

  def get(key: String): Option[BsonValue] =
    Option(underlying.get(key))

  def apply(key: String): BsonValue =
    val v = underlying.get(key)
    if v == null then throw new NoSuchElementException(s"Key '$key' not found in MutableDocument")
    v

  def update(key: String, value: BsonValue): Unit =
    underlying.put(key, value)

  def +=(kv: (String, BsonValue)): MutableDocument =
    underlying.put(kv._1, kv._2)
    this

  def -=(key: String): MutableDocument =
    underlying.remove(key)
    this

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

  def filter(p: ((String, BsonValue)) => Boolean): MutableDocument =
    val doc = new BsonDocument()
    iterator.filter(p).foreach { case (k, v) => doc.put(k, v) }
    new MutableDocument(doc)

  override def toString: String = underlying.toJson

object MutableDocument:

  def empty: MutableDocument = new MutableDocument(new BsonDocument())

  def apply(fields: (String, BsonValue)*): MutableDocument =
    val doc = new BsonDocument()
    fields.foreach { case (k, v) => doc.put(k, v) }
    new MutableDocument(doc)

  def fromBson(doc: BsonDocument): MutableDocument =
    new MutableDocument(doc)

  given BsonEncoder[MutableDocument] with
    def encode(d: MutableDocument): BsonValue = d.toBson

  given BsonDecoder[MutableDocument] with
    def decode(v: BsonValue): MutableDocument = v match
      case d: BsonDocument => MutableDocument.fromBson(d)
      case other           =>
        throw new BsonInvalidOperationException(s"Expected BsonDocument, got $other")
