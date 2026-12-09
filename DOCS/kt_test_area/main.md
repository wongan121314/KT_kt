val router = Router()
router.get("/home") { "Hello" }


so using that,

what if user want two apis  to be able to call it,

what about parameter variable

what about result

may be 

val router = Router()
router.get(*apis) .apply{id,age->

}

are there libraries that does that alrady

router = KtRouter()


router.get(*apis){res->}




router.start(port=8080).stop()