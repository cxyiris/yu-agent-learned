package com.yupi.yuaiagent.chatMemory;

import com.esotericsoftware.kryo.Kryo;
import com.esotericsoftware.kryo.io.Input;
import com.esotericsoftware.kryo.io.Output;

import org.objenesis.strategy.StdInstantiatorStrategy;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.messages.Message;



import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class FileBaseChatMemory implements ChatMemory {
//  先定义文件存储路径
    private  final  String BASE_DIR ;

    private static final Kryo kryo = new Kryo() ;
//在类的初始化的时候就动态的注册这个类
    static {
        kryo.setRegistrationRequired(false);
//        实例化策略
        kryo.setInstantiatorStrategy(new StdInstantiatorStrategy());
    }
//    构造对象时，指定文件保存目录
    public  FileBaseChatMemory(String dir){
        this.BASE_DIR = dir;
        File file = new File(dir);
        //        防止文件为空报错
        if(!file.exists()){
            file.mkdirs();
        }
    }

//    下面是增删查


    @Override
    public void add(String conversationId, List<Message> messages) {
//            多条消息的话
        List<Message> messages1 = getOrCreateConversation(conversationId);
        messages1.addAll(messages);
        saveConversation(conversationId,messages1);

    }

    @Override
    public List<Message> get(String conversationId, int lastN) {
        List<Message> messages1 = getOrCreateConversation(conversationId);

        return messages1.stream()
                .skip(Math.max(0,messages1.size()-lastN))
                .toList();
    }

    @Override
    public void clear(String conversationId) {
        File conversationFile = getConversationFile(conversationId);
        if (conversationFile.exists()){
            conversationFile.delete();
        }

    }
//    获取或者创建会话消息的列表

    /*
    * 如果历史会话有，读取然后加入信息列表中
    * ，如果没有，就直接返回空的列表
    * */
    private List<Message> getOrCreateConversation(String conversationId) {
        File file = getConversationFile(conversationId);
        List<Message> messages = new ArrayList<>();
        if (file.exists()) {
            try (Input input = new Input(new FileInputStream(file))) {
                messages = kryo.readObject(input, ArrayList.class);
            } catch (IOException e) {
                e.printStackTrace();
            }
       }
        return messages;
    }
    /*
    * 保存对话消息
    * */
    private void saveConversation(String conversationId, List<Message> messages) {
        File file = getConversationFile(conversationId);
        try (Output output = new Output(new FileOutputStream(file))) {
            kryo.writeObject(output, messages);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }


//通用方法，根据id获取当前会话的文件（每一个id单独保存)
    private File getConversationFile(String conversationId) {
       return new File(BASE_DIR, conversationId + ".kryo");
    }
}
