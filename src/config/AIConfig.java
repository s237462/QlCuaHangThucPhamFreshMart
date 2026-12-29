package config;

import java.net.URI;

/** Cấu hình bên ngoài mã nguồn. Không lưu API key vào project hoặc cơ sở dữ liệu. */
public record AIConfig(URI endpoint, String model, String key) {
    public static AIConfig tuMoiTruong() {
        String url=System.getenv("FRESHMART_AI_URL");
        String model=System.getenv("FRESHMART_AI_MODEL");
        String key=System.getenv("FRESHMART_AI_KEY");
        if(url==null||url.isBlank()||model==null||model.isBlank())return null;
        return new AIConfig(URI.create(url.strip()),model.strip(),key==null?"":key.strip());
    }
    public AIConfig {
        if(endpoint==null||endpoint.getHost()==null||endpoint.getUserInfo()!=null
            ||endpoint.getFragment()!=null||model==null||model.isBlank())
            throw new IllegalArgumentException("URL hoặc tên mô hình AI không hợp lệ.");
        String host=endpoint.getHost(),schema=endpoint.getScheme();
        boolean loop=host.equalsIgnoreCase("localhost")||host.equals("127.0.0.1")||host.equals("[::1]");
        if(!"https".equalsIgnoreCase(schema)&&!("http".equalsIgnoreCase(schema)&&loop))
            throw new IllegalArgumentException("API phải dùng HTTPS (HTTP chỉ cho phép localhost).");
        if(!loop&&(key==null||key.isBlank()))throw new IllegalArgumentException("Chưa cấu hình FRESHMART_AI_KEY.");
        if(key==null)key="";
    }
    @Override public String toString(){return "AIConfig[model="+model+", key=***]";}
}
