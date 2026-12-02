package dev.hua.ptcglive.client;

/** One stationary back and four overlapping packets. No card identity is needed. */
final class ShuffleAnimation {
    static final long DURATION_NS = 650_000_000L;
    static final int LAYERS = 5;
    // Measured vertical separation in card heights from the resting sleeve.
    private static final double[][] DROP = {
        {0,0},{16,1.63},{33,1.33},{50,1.04},{67,1.04},{83,.78},
        {100,.56},{117,.37},{133,.23},{150,.15},{183,.10},{233,.055},{300,0}
    };

    static double lift(double ms,int layer) {
        if(layer==0 || ms>=650) return 0;
        double elapsed=ms-50-(layer-1)*100;
        if(elapsed<=0 || elapsed>=300) return 0;
        int i=1;
        while(elapsed>DROP[i][0]) i++;
        double[] a=DROP[i-1],b=DROP[i];
        double t=(elapsed-a[0])/(b[0]-a[0]);
        return (a[1]+(b[1]-a[1])*t)*(1-(layer-1)*.015);
    }

    // The far Live deck touches the top rail. Send the packet toward the
    // playfield there so its full travel is visible on a landscape screen.
    static int verticalDirection(double deckTop,double height) {
        return deckTop>=1.7*height ? -1 : 1;
    }

    static PocketTableCamera.Pose pose(PocketTableCamera camera,PocketTableCamera.Pose deck,
                                       double lift,int direction,double projectedHeight) {
        if(lift==0) return deck;
        var center=camera.project(deck);
        double distance=projectedHeight*lift;
        var point=camera.plane(center.x()+distance*.10,center.y()+direction*distance,
            deck.y()+deck.height()*.025*lift);
        return deck.move(point.x()-deck.x(),point.y()-deck.y(),point.z()-deck.z())
            .angles(deck.tilt()+lift*2,deck.yaw()+lift*2.5);
    }
}
