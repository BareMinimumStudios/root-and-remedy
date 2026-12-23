package com.bareminimumstudios.rootandremedy.apothecary

/** Assign each addition a whole batch from one slot. A broad tag must not
 * reserve the only stack that also satisfies a later, narrower requirement. */
object IngredientSupply {
    fun mask(counts: IntArray, batch: Int, steps: Int, accepts: (Int, Int) -> Boolean): Int {
        require(batch > 0 && steps in 0..16)
        val slots = counts.indices.flatMap { slot -> List((counts[slot] / batch).coerceIn(0, steps)) { slot } }
        val owners = IntArray(slots.size) { -1 }
        val matches = Array(steps) { step -> counts.indices.filter { counts[it] >= batch && accepts(step, it) }.toSet() }
        fun assign(step: Int, visited: BooleanArray): Boolean {
            for (index in slots.indices) {
                if (visited[index] || slots[index] !in matches[step]) continue
                visited[index] = true
                if (owners[index] < 0 || assign(owners[index], visited)) {
                    owners[index] = step
                    return true
                }
            }
            return false
        }
        var result = 0
        for (step in 0 until steps) if (assign(step, BooleanArray(slots.size))) result = result or (1 shl step)
        return result
    }
}
