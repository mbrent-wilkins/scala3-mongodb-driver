package com.example.mongo.bson

import org.bson.BsonValue

/** Syntax / extensions for convenient Document construction. */
object syntax:

	/** BSON-aware field constructor.
		*
		* Example:
		*   import com.example.mongo.bson.baseCodecs.given
		*   import com.example.mongo.bson.syntax.*
		*   val doc = Document(
		*     "a" := 1,
		*     "b" := true,
		*     "c" := user,
		*     "d" := List(1, 2, 3)
		*   )
		*/
	extension (k: String)
		inline infix def :=[A](v: A)(using enc: BsonEncoder[A]): (String, BsonValue) =
			(k, enc.encode(v))