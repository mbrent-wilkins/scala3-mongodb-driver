import com.example.mongo.bson.*
import com.example.mongo.bson.baseCodecs.given
import com.example.mongo.bson.syntax.*
import com.mongodb.MongoClientSettings
import com.mongodb.client.{MongoClient, MongoClients}

import scala.concurrent.Await

@main def hello(): Unit =
  final case class User(name: String, age: Int) derives BsonCodecTC
  case class Address(street: String, zip: String) derives BsonCodecTC
  case class User2(name: String, age: Int, address: Address) derives BsonCodecTC

  enum Status:
    case Pending, Active, Disabled

  object Status:
    given BsonCodecTC[Status] = BsonCodecTC.enumByName

  sealed trait Shape derives BsonCodecTC

  object Shape:
    final case class Circle(radius: Double) extends Shape derives BsonCodecTC
    final case class Rectangle(w: Double, h: Double) extends Shape
        derives BsonCodecTC

  val u2 = User2("Alice", 42, Address("Main St", "12345"))
  val doc2 =
    Document("x" := u, "y" := User2("Alice", 42, Address("Main St", "12345")))
  for (k, v) <- doc2 do println(s"$k = $v")

  val mdoc = MutableDocument(
    "a" := 1,
    "b" := true
  )

  val mdocSaved = mdoc
  mdoc += ("c" := User2("Bob", 52, Address("Any Street", "80526")))
  mdoc.update("a", BsonEncoder[Int].encode(99))
  println(s"mdoc: $mdoc, mdocSaved: $mdocSaved")

  final case class User3(
      name: String,
      age: Int,
      address: Address,
      status: Status
  ) derives BsonCodecTC

  val u3 = User3("Ted", 32, Address("Some Street", "80526"), Status.Active)
  val doc3 = Document("account" := 182834, "user" := u3)

  println(s"doc3: $doc3")

  type AllDomainTypes = User3 *: Address *: Status *: EmptyTuple

//   val baseRegistry = MongoClientSettings.getDefaultCodecRegistry
//   val registry = DerivedCodecProvider.registryOf[AllDomainTypes](baseRegistry)
//   println(s"registry: $registry")

//   val settings = MongoClientSettings.builder().codecRegistry(registry).build()
//   println(s"mongo settings: $settings")

//   val client = MongoClients.create(settings)
//   val db = client.getDatabase("test")
//   println(s"db: $db"

  final case class Person(name: String, age: Int, status: Status)
      derives BsonCodecTC

  def await[T](obs: Observable[T]): T =
    Await.result(obs.head(), 5.seconds)

  val baseRegistry = MongoClientSettings.getDefaultCodecRegistry
  val registry =
    DerivedCodecProvider.registryOf[(Person, Status, Document)](baseRegistry)
  val settings = MongoClientSettings.builder().codecRegistry(registry).build()
  val client = MongoClients.create(settings)
  val db = client.getDatabase("bson_test_db")

  import org.bson.codecs.configuration.{
    CodecProvider,
    CodecRegistries,
    CodecRegistry
  }

  import scala.reflect.ClassTag

  val coll = db.getCollection[Document]("people").withCodecRegistry(registry)

  await(coll.deleteMany(Document()))

  val doc = Document(
    "name" := "Alice",
    "age" := 30,
    "status" := Status.Active
  )

  val result = await(coll.insertOne(doc))
  println(s"result: $result")

  val result = await(coll.find(equal("name", "Alice")).first())
  println(s"result: $result")
