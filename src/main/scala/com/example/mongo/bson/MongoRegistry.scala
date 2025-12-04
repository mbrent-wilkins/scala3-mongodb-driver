package com.example.mongo.bson

import scala.compiletime.{erasedValue, summonInline}
import scala.reflect.ClassTag

import org.bson.*
import org.bson.codecs.{BsonDocumentCodec, Codec, DecoderContext, EncoderContext}
import org.bson.codecs.configuration.{CodecProvider, CodecRegistries, CodecRegistry}

/** Bridge from BsonEncoder/BsonDecoder to MongoDB `Codec[A]`. */
final class TypeclassCodec[A](using
  enc: BsonEncoder[A],
  dec: BsonDecoder[A],
  ct: ClassTag[A]
) extends Codec[A]:

  private val bsonDocCodec = new BsonDocumentCodec()

  override def getEncoderClass(): Class[A] =
    ct.runtimeClass.asInstanceOf[Class[A]]

  override def encode(
    writer: BsonWriter,
    value: A,
    ctx: EncoderContext
  ): Unit =
    val bson: BsonValue = enc.encode(value)

    val doc: BsonDocument = bson match
      case d: BsonDocument => d
      case other           =>
        val wrap = new BsonDocument()
        wrap.put("value", other)
        wrap

    bsonDocCodec.encode(writer, doc, ctx)

  override def decode(
    reader: BsonReader,
    ctx: DecoderContext
  ): A =
    val doc: BsonDocument = bsonDocCodec.decode(reader, ctx)

    val root: BsonValue =
      if doc.size == 1 && doc.containsKey("value") then doc.get("value")
      else doc

    dec.decode(root)

object TypeclassCodec:
  def apply[A: ClassTag](using BsonEncoder[A], BsonDecoder[A]): Codec[A] =
    new TypeclassCodec[A]

/** CodecProvider that uses our BsonEncoder/BsonDecoder typeclasses. */
final class DerivedCodecProvider private (
  entries: Map[Class[?], Codec[?]]
) extends CodecProvider:

  override def get[T](clazz: Class[T], registry: CodecRegistry): Codec[T] =
    entries.get(clazz).map(_.asInstanceOf[Codec[T]]).orNull

object DerivedCodecProvider:

  final class Entry[A](val clazz: Class[A], val codec: Codec[A])

  object Entry:
    def apply[A](using
      ct: ClassTag[A],
      enc: BsonEncoder[A],
      dec: BsonDecoder[A]
    ): Entry[A] =
      new Entry(ct.runtimeClass.asInstanceOf[Class[A]], TypeclassCodec[A])

  def apply(entries: Entry[?]*): CodecProvider =
    new DerivedCodecProvider(entries.map(e => e.clazz -> e.codec).toMap)

  def registry(base: CodecRegistry, entries: Entry[?]*): CodecRegistry =
    CodecRegistries.fromRegistries(
      CodecRegistries.fromProviders(DerivedCodecProvider(entries*)),
      base
    )

  // -------- Tuple-based helpers --------

  inline def entriesOf[Ts <: Tuple]: List[Entry[?]] =
    inline erasedValue[Ts] match
      case _: EmptyTuple => Nil
      case _: (h *: t)   =>
        val head = Entry[h](using
          summonInline[ClassTag[h]],
          summonInline[BsonEncoder[h]],
          summonInline[BsonDecoder[h]]
        )
        head :: entriesOf[t]

  inline def registryOf[Ts <: Tuple](base: CodecRegistry): CodecRegistry =
    val entries = entriesOf[Ts]
    registry(base, entries.toSeq*)

  inline def registryFor[A](base: CodecRegistry)(using
    ClassTag[A],
    BsonEncoder[A],
    BsonDecoder[A]
  ): CodecRegistry =
    registry(base, Entry[A])
