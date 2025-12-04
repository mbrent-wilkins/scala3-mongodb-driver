/*
package com.example.mongo.bson.test

import com.example.mongo.bson.*
import com.example.mongo.bson.baseCodecs.given
import com.example.mongo.bson.mongo.*
import com.example.mongo.bson.syntax.*
import org.bson.*
import org.mongodb.scala.*
import org.mongodb.scala.model.Filters.*
import org.mongodb.scala.model.ReplaceOptions
import org.mongodb.scala.model.Updates.*
import org.scalatest.funsuite.AnyFunSuite
import org.scalatest.matchers.should.Matchers.*

import scala.concurrent.Await
import scala.concurrent.ExecutionContext.Implicits.global
import scala.concurrent.duration.*

// ---------------------------------------------------------------------------
// SAMPLE TYPES
// ---------------------------------------------------------------------------

//enum Status:
//	case Pending, Active, Disabled
//
//object Status:
//	given BsonCodecTC[Status] = BsonCodecTC.enumByName

final case class Person(name: String, age: Int, status: Status) derives BsonCodecTC

// ---------------------------------------------------------------------------
// Util helpers
// ---------------------------------------------------------------------------

def await[T](obs: Observable[T]): T =
	Await.result(obs.head(), 5.seconds)

class MongoIntegrationSpec extends AnyFunSuite:

	val client = MongoClient("mongodb://localhost:27017")
	val db     = client.getDatabase("bson_test_db")

	// our custom registry with codecs for Person, Status, Document, etc.
	val registry: CodecRegistry =
		DerivedCodecProvider.registryOf[(Person, Status, Document)](
			MongoClient.DEFAULT_CODEC_REGISTRY
		)

	val coll = db.getCollection[Document]("people").withCodecRegistry(registry)

	// Clean collection before running
	await(coll.deleteMany(Document()))

	// -------------------------------------------------------------------------
	// Insert a Document
	// -------------------------------------------------------------------------

	test("insert a custom BSON Document into MongoDB") {

		val doc = Document(
			"name" := "Alice",
			"age"  := 30,
			"status" := Status.Active
		)

		val result = await(coll.insertOne(doc))
		result.wasAcknowledged() shouldBe true
	}

	// -------------------------------------------------------------------------
	// Read it back
	// -------------------------------------------------------------------------

	test("read a Document back") {

		val result = await(coll.find(equal("name", "Alice")).first())

		result("name") shouldBe BsonString("Alice")
		result("age") shouldBe BsonInt32(30)
		result("status") shouldBe BsonString("Active")
	}

	// -------------------------------------------------------------------------
	// Update a field
	// -------------------------------------------------------------------------

	test("update a Document field") {

		val updateOp =
			coll.updateOne(equal("name", "Alice"), set("age", 31))

		val result = await(updateOp)
		result.getModifiedCount shouldBe 1L

		val updated = await(coll.find(equal("name", "Alice")).first())
		updated("age") shouldBe BsonInt32(31)
	}

	// -------------------------------------------------------------------------
	// Replace entire document using our Document class
	// -------------------------------------------------------------------------

	test("replace entire Document using our immutable Document") {

		val newDoc = Document(
			"name"   := "Alice",
			"age"    := 32,
			"status" := Status.Disabled
		)

		val replaceOp =
			coll.replaceOne(
				equal("name", "Alice"),
				newDoc,
				ReplaceOptions().upsert(false)
			)

		val result = await(replaceOp)
		result.getModifiedCount shouldBe 1L

		val fetched = await(coll.find(equal("name", "Alice")).first())
		fetched("age") shouldBe BsonInt32(32)
		fetched("status") shouldBe BsonString("Disabled")
	}

	// -------------------------------------------------------------------------
	// Delete the document
	// -------------------------------------------------------------------------

	test("delete the Document") {
		val result = await(coll.deleteOne(equal("name", "Alice")))
		result.getDeletedCount shouldBe 1L
	}

	// -------------------------------------------------------------------------
	// Case class round-trip integration test
	// -------------------------------------------------------------------------

	val pcoll = db
		.getCollection[Person]("people_obj")
		.withCodecRegistry(registry)

	test("insert & fetch a case class using derived codec") {

		val p = Person("Bob", 44, Status.Pending)
		await(pcoll.deleteMany(Document()))

		await(pcoll.insertOne(p))

		val out = await(pcoll.find(equal("name", "Bob")).first())

		out shouldBe Person("Bob", 44, Status.Pending)
	}

	// -------------------------------------------------------------------------
	// Updating case class values in-place
	// -------------------------------------------------------------------------

	test("update an encoded case class in Mongo") {

		await(pcoll.deleteMany(Document()))
		val p = Person("Carl", 20, Status.Active)
		await(pcoll.insertOne(p))

		// Replace entire Person document
		val u = p.copy(age = 21, status = Status.Disabled)

		val result = await(
			pcoll.replaceOne(equal("name", "Carl"), u)
		)

		result.getModifiedCount shouldBe 1

		val out = await(pcoll.find(equal("name", "Carl")).first())
		out shouldBe u
	}

	// -------------------------------------------------------------------------
	// Document + case class mixed update
	// -------------------------------------------------------------------------

	test("read as Document, modify, write back as Document") {

		await(coll.deleteMany(Document()))

		val d = Document(
			"name" := "Dora",
			"age"  := 18,
			"status" := Status.Pending
		)

		await(coll.insertOne(d))

		val fetched = await(coll.find(equal("name", "Dora")).first())

		val updatedDoc =
			fetched.updated("age", BsonInt32(19))
							.updated("status", BsonString("Active"))

		await(coll.replaceOne(equal("name", "Dora"), updatedDoc))

		val out = await(coll.find(equal("name", "Dora")).first())
		out("age") shouldBe BsonInt32(19)
		out("status") shouldBe BsonString("Active")
	}
 */
