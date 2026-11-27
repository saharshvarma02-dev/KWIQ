package com.kwiq.business;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
@Component @Order(1)
public class SeedData implements CommandLineRunner {
  private final CategoryRepository cats; private final BusinessRepository biz; private final boolean seed;
  public SeedData(CategoryRepository c,BusinessRepository b,@Value("${kwiq.seed}") boolean s){cats=c;biz=b;seed=s;}
  @Override public void run(String... args){
    if(!seed||cats.count()>0) return;
    String[] names={"Plumbing","Electrician","AC Repair","Carpenter","Salon","Tailor","Mobile Repair","Appliance Repair","RO Service","Cleaning","Painter","Automobile Services","Home Maintenance","Computer Repair","Beauty Services"};
    Map<String,Category> m=new LinkedHashMap<>();
    for(String n:names) m.put(n,cats.save(new Category(n,n.toLowerCase().replace(' ','-'))));
    String[][] cities={{"Delhi","Dwarka","28.59","77.05"},{"Nagpur","Dharampeth","21.14","79.07"},{"Mumbai","Andheri","19.12","72.85"}};
    String[] pre={"Apex","QuickFix","Raj","Sunrise","Metro","Prime","Urban","Trusty"};
    Random r=new Random(7); List<Business> out=new ArrayList<>();
    for(var e:m.entrySet()) for(var c:cities){ int k=1+r.nextInt(2);
      for(int i=0;i<k;i++){ String p=pre[r.nextInt(pre.length)];
        out.add(new Business(p+" "+e.getKey()+" Services","Fictional listing: "+e.getKey().toLowerCase()+" services in "+c[1]+".",e.getValue(),c[0],c[1],
          "+91900000"+String.format("%04d",r.nextInt(10000)),1+r.nextInt(15),20+r.nextInt(300),Math.round((3.9+r.nextDouble()*1.1)*10)/10.0,
          100+r.nextInt(12)*50,r.nextBoolean(),Double.parseDouble(c[2])+r.nextDouble()*0.05,Double.parseDouble(c[3])+r.nextDouble()*0.05)); } }
    biz.saveAll(out);
  }
}
