package com.example.mongo.bson

import scala.compiletime.{constValue, erasedValue, summonInline}
import scala.deriving.Mirror
import scala.reflect.ClassTag

import org.bson.*
import org.bson.BsonInvalidOperationException

trait BsonEncoder[A]:
  def encode(value: A): BsonValue

trait BsonDecoder[A]:
  def decode(value: BsonValue): A

trait BsonCodecTC[A] extends BsonEncoder[A], BsonDecoder[A]

object BsonEncoder:
  inline def apply[A](using enc: BsonEncoder[A]) = enc

object BsonDecoder:
  inline def apply[A](using dec: BsonDecoder[A]) = dec

final case class SumEncoding(
  discriminatorField: String = "_type",
  valueField: String = "_value"
)

object SumEncoding:
  given default: SumEncoding = SumEncoding()

object BsonCodecTC:

  inline given derived[A](using m: Mirror.Of[A]): BsonCodecTC[A] =
    auto.derivedNonEnum[A](m)

  def enumByName[A](using ct: ClassTag[A]): BsonCodecTC[A] =
    new BsonCodecTC[A]:

      def encode(a: A): BsonValue =
        new BsonString(a.toString)

      def decode(v: BsonValue): A =
        val name = v match
          case s: BsonString => s.getValue
          case other         =>
            throw new BsonInvalidOperationException(
              s"Expected BsonString for enum, got $other"
            )

        val clazz  = ct.runtimeClass
        val method = clazz.getMethod("valueOf", classOf[String])
        method.invoke(null, name).asInstanceOf[A]

object auto:

  inline def labelsOf[T <: Tuple]: List[String] =
    inline erasedValue[T] match
      case _: EmptyTuple => Nil
      case _: (h *: t)   => constValue[h].asInstanceOf[String] :: labelsOf[t]

  inline def encodersOf[T <: Tuple]: List[BsonEncoder[Any]] =
    inline erasedValue[T] match
      case _: EmptyTuple => Nil
      case _: (h *: t)   =>
        summonInline[BsonEncoder[h]].asInstanceOf[BsonEncoder[Any]] :: encodersOf[t]

  inline def decodersOf[T <: Tuple]: List[BsonDecoder[Any]] =
    inline erasedValue[T] match
      case _: EmptyTuple => Nil
      case _: (h *: t)   =>
        summonInline[BsonDecoder[h]].asInstanceOf[BsonDecoder[Any]] :: decodersOf[t]

  final class ProductCodecImpl[A](
    m: Mirror.ProductOf[A],
    labels: Array[String],
    encoders: Array[BsonEncoder[Any]],
    decoders: Array[BsonDecoder[Any]]
  ) extends BsonCodecTC[A]:

    def encode(a: A): BsonValue =
      val prod = a.asInstanceOf[Product]
      val it   = prod.productIterator
      val doc  = new BsonDocument()
      var i    = 0
      while i < labels.length do
        doc.put(labels(i), encoders(i).encode(it.next()))
        i += 1
      doc

    def decode(v: BsonValue): A =
      val doc    = v.asDocument()
      val values = new Array[Any](labels.length)

      var i = 0
      while i < labels.length do
        values(i) = decoders(i).decode(doc.get(labels(i)))
        i += 1

      m.fromProduct(new Product:
        def productArity: Int           = values.length
        def productElement(i: Int): Any = values(i)
        def canEqual(x: Any): Boolean   = true)

  final class SumCodecImpl[A](
    m: Mirror.SumOf[A],
    labels: Array[String],
    encoders: Array[BsonEncoder[Any]],
    decoders: Array[BsonDecoder[Any]],
    se: SumEncoding
  ) extends BsonCodecTC[A]:

    def encode(a: A): BsonValue =
      val idx = m.ordinal(a)
      val doc = new BsonDocument()
      doc.put(se.discriminatorField, new BsonString(labels(idx)))

      val encoded = encoders(idx).encode(a)
      encoded match
        case d: BsonDocument =>
          d.forEach((k, v) => doc.put(k, v))
        case other =>
          doc.put(se.valueField, other)

      doc

    def decode(v: BsonValue): A =
      val doc = v.asDocument()

      val tag = doc.get(se.discriminatorField) match
        case s: BsonString => s.getValue
        case _             =>
          throw new BsonInvalidOperationException(
            s"Missing discriminator ${se.discriminatorField}"
          )

      val idx = labels.indexOf(tag)
      if idx < 0 then throw new BsonInvalidOperationException(s"Unknown constructor: $tag")

      val dec   = decoders(idx)
      val value =
        if doc.containsKey(se.valueField) then dec.decode(doc.get(se.valueField))
        else dec.decode(doc)

      value.asInstanceOf[A]

  inline def derivedNonEnum[A](m: Mirror.Of[A]): BsonCodecTC[A] =
    inline m match
      case p: Mirror.ProductOf[A] =>
        new ProductCodecImpl[A](
          p,
          labelsOf[p.MirroredElemLabels].toArray,
          encodersOf[p.MirroredElemTypes].toArray,
          decodersOf[p.MirroredElemTypes].toArray
        )

      case s: Mirror.SumOf[A] =>
        new SumCodecImpl[A](
          s,
          labelsOf[s.MirroredElemLabels].toArray,
          encodersOf[s.MirroredElemTypes].toArray,
          decodersOf[s.MirroredElemTypes].toArray,
          summon[SumEncoding]
        )
