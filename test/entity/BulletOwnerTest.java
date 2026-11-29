package entity;

import static org.junit.Assert.assertEquals;

import java.util.HashSet;
import java.util.Set;

import org.junit.Test;

/** bullets remember who fired them, and the pool forgets it. */
public class BulletOwnerTest {

    @Test
    public void newBulletHasNoOwner() {
        assertEquals(Bullet.NO_OWNER, BulletPool.getBullet(10, 10, -5).getOwner());
    }

    @Test
    public void ownerIsKept() {
        Bullet b = BulletPool.getBullet(10, 10, -5);
        b.setOwner(2);
        assertEquals(2, b.getOwner());
    }

    @Test
    public void reusedBulletLosesItsOldOwner() {
        Bullet b = BulletPool.getBullet(10, 10, -5);
        b.setOwner(1);
        Set<Bullet> used = new HashSet<Bullet>();
        used.add(b);
        BulletPool.recycle(used);

        Bullet again = BulletPool.getBullet(20, 20, 5);
        assertEquals(Bullet.NO_OWNER, again.getOwner());
    }
}