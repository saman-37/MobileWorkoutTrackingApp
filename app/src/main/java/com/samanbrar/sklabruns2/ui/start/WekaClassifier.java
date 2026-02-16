package com.samanbrar.sklabruns2.ui.start;

//Classifier given by Weka
class WekaClassifier {

    public static double classify(Object[] i)
            throws Exception {

        double p = Double.NaN;
        p = WekaClassifier.N215a428c0(i);
        return p;
    }
    static double N215a428c0(Object []i) {
        double p = Double.NaN;
        if (i[3] == null) {
            p = 0;
        } else if (((Double) i[3]).doubleValue() <= 1.78027) {
            p = 0;
        } else if (((Double) i[3]).doubleValue() > 1.78027) {
            p = WekaClassifier.N5c236b041(i);
        }
        return p;
    }
    static double N5c236b041(Object []i) {
        double p = Double.NaN;
        if (i[64] == null) {
            p = 1;
        } else if (((Double) i[64]).doubleValue() <= 14.534508) {
            p = WekaClassifier.N107b15702(i);
        } else if (((Double) i[64]).doubleValue() > 14.534508) {
            p = 2;
        }
        return p;
    }
    static double N107b15702(Object []i) {
        double p = Double.NaN;
        if (i[4] == null) {
            p = 1;
        } else if (((Double) i[4]).doubleValue() <= 14.034383) {
            p = WekaClassifier.N23d91c713(i);
        } else if (((Double) i[4]).doubleValue() > 14.034383) {
            p = 1;
        }
        return p;
    }
    static double N23d91c713(Object []i) {
        double p = Double.NaN;
        if (i[11] == null) {
            p = 1;
        } else if (((Double) i[11]).doubleValue() <= 2.439491) {
            p = WekaClassifier.N50e474a44(i);
        } else if (((Double) i[11]).doubleValue() > 2.439491) {
            p = 0;
        }
        return p;
    }
    static double N50e474a44(Object []i) {
        double p = Double.NaN;
        if (i[6] == null) {
            p = 1;
        } else if (((Double) i[6]).doubleValue() <= 1.962005) {
            p = 1;
        } else if (((Double) i[6]).doubleValue() > 1.962005) {
            p = 2;
        }
        return p;
    }
}
